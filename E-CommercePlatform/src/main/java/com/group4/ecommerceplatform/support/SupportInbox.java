package com.group4.ecommerceplatform.support;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class SupportInbox {
    private final JdbcTemplate db;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final SimpMessagingTemplate broker;

    record Change(String email, String sender, String content, LocalDateTime time) {}
    record ThreadInfo(int id, int customer, Integer owner, String status, LocalDateTime opened,
                      LocalDateTime started, LocalDateTime first) {}

    @TransactionalEventListener
    public void notifyClients(Change event) {
        // Shared channel contains no customer, message or assignment data.
        broker.convertAndSend("/topic/support","refresh");
        if (event.email()!=null) broker.convertAndSendToUser(event.email(),"/topic/messages",
                Map.of("senderName",event.sender(),"content",event.content(),
                        "timestamp",event.time().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))));
    }

    @TransactionalEventListener
    public void refresh(StaffSessions.Revoked event) { broker.convertAndSend("/topic/support","refresh"); }

    private static AccessDeniedException denied() { return new AccessDeniedException("Không có quyền truy cập"); }
    private static String text(String value,int max) {
        if (value==null || value.isBlank() || value.length()>max) throw new IllegalArgumentException();
        return value.strip();
    }

    // Serialize mutations on one thread across SQL Server and H2. Lock staff before thread.
    private ThreadInfo lock(int id) {
        if (db.update("UPDATE support_conversations SET updated_at=updated_at WHERE id=?",id)!=1) throw denied();
        return db.queryForObject("SELECT * FROM support_conversations WHERE id=?", (rs,n) ->
                new ThreadInfo(id,rs.getInt("customer_id"),rs.getObject("assigned_staff_id",Integer.class),
                        rs.getString("status"),rs.getObject("created_at",LocalDateTime.class),
                        rs.getObject("started_at",LocalDateTime.class),rs.getObject("first_reply_at",LocalDateTime.class)),id);
    }

    private void log(ThreadInfo c,int actor,Integer owner,String action,String note,Long response,Long handling,LocalDateTime now) {
        db.update("""
            INSERT INTO support_events(conversation_id,actor_id,previous_id,owner_id,action_name,note,
                                       response_seconds,handling_seconds,created_at) VALUES(?,?,?,?,?,?,?,?,?)
            """,c.id,actor,c.owner,owner,action,note,response,handling,now);
    }

    @Transactional
    public void receive(int customer,String content) {
        users.lockAccount(customer).filter(u -> "USER".equals(u.getRole()) && u.getIsActive()).orElseThrow(SupportInbox::denied);
        LocalDateTime now=LocalDateTime.now();
        db.update("""
            INSERT INTO support_conversations(customer_id,created_at,updated_at)
            SELECT ?,?,? WHERE NOT EXISTS(SELECT 1 FROM support_conversations WHERE customer_id=?)
            """,customer,now,now,customer);
        int id=db.queryForObject("SELECT id FROM support_conversations WHERE customer_id=?",Integer.class,customer);
        var c=lock(id);
        if ("CLOSED".equals(c.status)) {
            db.update("""
                UPDATE support_conversations SET status='OPEN',assigned_staff_id=NULL,created_at=?,started_at=NULL,
                closed_at=NULL,first_reply_at=NULL,transfer_note=NULL WHERE id=?
                """,now,id);
            log(c,customer,null,"REOPEN",null,null,null,now);
        }
        db.update("UPDATE support_conversations SET updated_at=? WHERE id=?",now,id);
        db.update("INSERT INTO messages(sender_id,conversation_id,type,content,is_read,created_at) VALUES(?,?,0,?,FALSE,?)",
                customer,id,text(content,2000),now);
        events.publishEvent(new Change(null,null,null,now));
    }

    private User active(int id,String role) {
        return users.lockAccount(id).filter(u -> role.equals(u.getRole()) && u.getIsActive()).orElseThrow(SupportInbox::denied);
    }

    @Transactional
    public Object act(CustomUserDetails actor,int id,String action,Integer target,String body) {
        int uid=actor.getId();
        boolean admin="ADMIN".equals(actor.getRole());
        User account=active(uid,admin?"ADMIN":"STAFF");
        if (actor.getSessionVersion()!=account.getSessionVersion()) throw denied();
        if ("assign".equals(action)) {
            if (!admin || target==null) throw denied();
            active(target,"STAFF");
        }
        var c=lock(id);
        var now=LocalDateTime.now();
        boolean mine=Objects.equals(c.owner,uid);
        if ("claim".equals(action) || "assign".equals(action)) {
            if ("CLOSED".equals(c.status) || (!admin && !"OPEN".equals(c.status))) throw denied();
            int owner="assign".equals(action)?target:uid;
            db.update("""
                UPDATE support_conversations SET assigned_staff_id=?,status='IN_PROGRESS',updated_at=?,
                started_at=COALESCE(started_at,?),transfer_note=NULL WHERE id=?
                """,owner,now,now,id);
            log(c,uid,owner,"ASSIGN",c.owner==null?null:"Chuyển giao",null,null,now);
        } else {
            if (!admin && !mine) throw denied();
            if ("read".equals(action)) {
                if (mine && db.update("UPDATE messages SET is_read=TRUE WHERE conversation_id=? AND type=0 AND is_read=FALSE",id)>0)
                    events.publishEvent(new Change(null,null,null,now));
                return db.queryForList("""
                    SELECT m.type,m.content,m.created_at,u.full_name FROM messages m JOIN users u ON u.id=m.sender_id
                    WHERE m.conversation_id=? ORDER BY m.created_at,m.id
                    """,id);
            }
            if ("CLOSED".equals(c.status)) throw denied();
            switch(action) {
                case "request" -> {
                    if (!mine) throw denied();
                    String note=text(body,250);
                    db.update("UPDATE support_conversations SET transfer_note=?,updated_at=? WHERE id=?",note,now,id);
                    log(c,uid,c.owner,"REQUEST",note,null,null,now);
                }
                case "close" -> {
                    if (c.owner==null) throw denied();
                    db.update("UPDATE support_conversations SET status='CLOSED',closed_at=?,updated_at=?,transfer_note=NULL WHERE id=?",now,now,id);
                    db.update("UPDATE messages SET is_read=TRUE WHERE conversation_id=? AND type=0",id);
                    log(c,uid,c.owner,"CLOSE",null,null,seconds(c.started,now),now);
                }
                case "reply" -> {
                    String message=text(body,2000);
                    int owner=c.owner==null?uid:c.owner;
                    if (c.owner==null) log(c,uid,owner,"ASSIGN",null,null,null,now);
                    db.update("""
                        UPDATE support_conversations SET assigned_staff_id=?,status='IN_PROGRESS',updated_at=?,
                        started_at=COALESCE(started_at,?),first_reply_at=COALESCE(first_reply_at,?) WHERE id=?
                        """,owner,now,now,now,id);
                    db.update("INSERT INTO messages(sender_id,receiver_id,conversation_id,type,content,is_read,created_at) VALUES(?,?,?,1,?,FALSE,?)",
                            uid,c.customer,id,message,now);
                    db.update("UPDATE messages SET is_read=TRUE WHERE conversation_id=? AND type=0",id);
                    log(c,uid,owner,"REPLY",null,c.first==null?seconds(c.opened,now):null,null,now);
                    String email=db.queryForObject("SELECT email FROM users WHERE id=?",String.class,c.customer);
                    events.publishEvent(new Change(email,account.getFullName(),message,now));
                    return Map.of("ok",true);
                }
                default -> throw new IllegalArgumentException();
            }
        }
        events.publishEvent(new Change(null,null,null,now));
        return Map.of("ok",true);
    }

    private long seconds(LocalDateTime from,LocalDateTime to) {
        return Math.max(0,Duration.between(from,to).getSeconds());
    }

    @Transactional(readOnly=true)
    public Object list(CustomUserDetails actor) {
        int uid=actor.getId();
        boolean admin="ADMIN".equals(actor.getRole());
        var rows=db.queryForList("""
            SELECT c.id,c.status,c.updated_at,c.started_at,c.transfer_note,a.full_name owner_name,
             CASE WHEN c.status='OPEN' AND ?=0 THEN NULL ELSE u.full_name END customer_name,
             CASE WHEN c.status='OPEN' AND ?=0 THEN NULL ELSE LEFT(m.content,90) END preview,
             (SELECT COUNT(*) FROM messages x WHERE x.conversation_id=c.id AND x.type=0 AND x.is_read=FALSE) unread
            FROM support_conversations c JOIN users u ON u.id=c.customer_id
            LEFT JOIN users a ON a.id=c.assigned_staff_id
            LEFT JOIN messages m ON m.id=(SELECT MAX(y.id) FROM messages y WHERE y.conversation_id=c.id)
            WHERE ?=1 OR c.status='OPEN' OR c.assigned_staff_id=? ORDER BY c.updated_at DESC
            """,admin?1:0,admin?1:0,admin?1:0,uid);
        return Map.of("items",rows,"name",actor.getFullName(),
                "completed",db.queryForObject("SELECT COUNT(*) FROM support_events WHERE owner_id=? AND action_name='CLOSE'",Integer.class,uid),
                "staff",admin?db.queryForList("SELECT id,full_name FROM users WHERE role='STAFF' AND is_active=TRUE ORDER BY full_name"):List.of());
    }
}
