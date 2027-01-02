package com.group4.ecommerceplatform.services.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

@Component
public class OrderMailOutbox {
    private final JdbcTemplate jdbc;
    private final StoreMail mail;
    private final boolean enabled;
    public OrderMailOutbox(JdbcTemplate jdbc,StoreMail mail,@Value("${pcgear.mail.enabled:false}") boolean enabled){
        this.jdbc=jdbc;this.mail=mail;this.enabled=enabled;
    }
    private record Pending(long id,String to,String subject,String body,int attempts){}
    // At-least-once delivery: SMTP cannot guarantee exact-once if process dies after SMTP accepts the message.
    @Scheduled(fixedDelayString="${pcgear.mail.poll-ms:15000}",initialDelayString="${pcgear.mail.initial-delay-ms:15000}")
    public void sendPending(){
        if(!enabled||!mail.available())return;
        Instant now=Instant.now();Timestamp at=Timestamp.from(now);
        // Recover abandoned claims; max 5 attempts includes abandoned claims.
        jdbc.update("update email_outbox set state='FAILED',claim_id=null where state='SENDING' and next_attempt_at<=? and attempts>=5",at);
        jdbc.update("update email_outbox set state='PENDING',claim_id=null where state='SENDING' and next_attempt_at<=? and attempts<5",at);
        var rows=jdbc.query("select id,recipient,subject,body,attempts from email_outbox where state='PENDING' and next_attempt_at<=? and attempts<5 order by id offset 0 rows fetch next 20 rows only",
                (rs,n)->new Pending(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getInt(5)),at);
        for(var row:rows){
            String claim=UUID.randomUUID().toString();
            int n=jdbc.update("update email_outbox set state='SENDING',attempts=attempts+1,next_attempt_at=?,claim_id=? where id=? and state='PENDING' and attempts=? and next_attempt_at<=?",
                    Timestamp.from(Instant.now().plusSeconds(120)),claim,row.id,row.attempts,Timestamp.from(Instant.now()));
            if(n!=1)continue;
            try{
                mail.send(row.to,row.subject,row.body);
                jdbc.update("update email_outbox set state='SENT',sent_at=?,claim_id=null where id=? and claim_id=?",Timestamp.from(Instant.now()),row.id,claim);
            }catch(RuntimeException ex){
                int tries=row.attempts+1;
                jdbc.update("update email_outbox set state=?,next_attempt_at=?,claim_id=null where id=? and claim_id=?",
                    tries>=5?"FAILED":"PENDING",Timestamp.from(Instant.now().plusSeconds(60L*tries)),row.id,claim);
            }
        }
    }
    @Scheduled(fixedDelay=3600000,initialDelay=3600000)
    public void cleanup(){
        // Preserve cooldown/window for an hour; purge stale pending registration PII after 24h.
        jdbc.update("delete from email_challenges where window_start<?",Timestamp.from(Instant.now().minus(Duration.ofHours(24))));
    }
}
