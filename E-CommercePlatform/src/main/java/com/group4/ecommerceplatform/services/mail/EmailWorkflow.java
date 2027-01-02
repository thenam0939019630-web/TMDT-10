package com.group4.ecommerceplatform.services.mail;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.auth.impl.AuthServiceImpl;
import com.group4.ecommerceplatform.security.SocketRevocation;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.*;
import java.sql.Timestamp;
import java.util.*;

@Service
public class EmailWorkflow {
    public static final String REGISTER="REGISTER", RESET="RESET";
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final UserRepository users;
    private final AuthServiceImpl auth;
    private final PasswordEncoder passwords;
    private final StoreMail mail;
    private final ApplicationEventPublisher events;
    private final OtpRules rules;
    public EmailWorkflow(JdbcTemplate jdbc,TransactionTemplate tx,UserRepository users,AuthServiceImpl auth,
            PasswordEncoder passwords,StoreMail mail,ApplicationEventPublisher events,@Value("${pcgear.otp.secret:}") String secret){
        this.jdbc=jdbc;this.tx=tx;this.users=users;this.auth=auth;this.passwords=passwords;this.mail=mail;this.events=events;
        byte[] key;if(secret.isBlank()){key=new byte[32];new java.security.SecureRandom().nextBytes(key);}else key=Base64.getDecoder().decode(secret);
        this.rules=new OtpRules(key);
    }
    private record Row(String id,String email,String purpose,String digest,Instant expires,Instant next,Instant window,
                       int sends,int attempts,boolean consumed,String fullName,String passwordHash,String phone,String address,Integer userId,Long userVersion){}
    private static final String SELECT="select challenge_id,email,purpose,code_digest,expires_at,next_send_at,window_start,send_count,attempts_left,consumed,full_name,password_hash,phone,address,user_id,user_version from email_challenges";
    private Row get(String condition,Object... params){
        var rows=jdbc.query(SELECT+condition,(rs,n)->new Row(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),
            rs.getTimestamp(5).toInstant(),rs.getTimestamp(6).toInstant(),rs.getTimestamp(7).toInstant(),rs.getInt(8),rs.getInt(9),rs.getBoolean(10),
            rs.getString(11),rs.getString(12),rs.getString(13),rs.getString(14),rs.getObject(15,Integer.class),rs.getObject(16,Long.class)),params);
        return rows.isEmpty()?null:rows.getFirst();
    }
    private record Issued(String id,String email,String code,String purpose){}
    private String normalize(String email){
        if(email==null||email.length()>255||!email.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("Email không hợp lệ");
        return email.trim().toLowerCase(Locale.ROOT);
    }
    public String register(User submitted){
        requireMail();
        // No user row exists before ownership is demonstrated; password is BCrypt before storing.
        User prepared=auth.prepareRegistration(submitted);
        if(prepared.getPhone()!=null&&prepared.getPhone().length()>20||prepared.getAddress()!=null&&prepared.getAddress().length()>500)
            throw new IllegalArgumentException("Thông tin nhận hàng quá dài");
        return deliver(issue(prepared.getEmail(),REGISTER,prepared.getFullName(),prepared.getPassword(),prepared.getPhone(),prepared.getAddress(),null,null));
    }
    public String reset(String input){
        requireMail(); String email=normalize(input);
        var u=users.findByEmail(email).filter(x->Boolean.TRUE.equals(x.getIsActive())&&"USER".equals(x.getRole()));
        // Public response and page do not distinguish unknown, locked, or admin accounts.
        if(u.isEmpty())return UUID.randomUUID().toString();
        try{return deliver(issue(email,RESET,null,null,null,null,u.get().getId(),u.get().getSessionVersion()));}
        catch(IllegalArgumentException ex){return UUID.randomUUID().toString();}
    }
    private void requireMail(){if(!mail.available())throw new IllegalStateException("Dịch vụ Email chưa được cấu hình. Vui lòng liên hệ quản trị viên.");}
    private Issued issue(String email,String purpose,String name,String hash,String phone,String address,Integer uid,Long version){
        try{return tx.execute(status->{
            Instant now=Instant.now();Row old=get(" where email=? and purpose=?",email,purpose);
            if(old!=null&&!OtpRules.canSend(now,old.next,old.window,old.sends))throw new IllegalArgumentException("Vui lòng đợi trước khi yêu cầu mã mới (tối đa 5 lần/giờ).");
            String id=UUID.randomUUID().toString(),code=OtpRules.generate(),digest=rules.digest(id,purpose,email,code);
            Timestamp expiry=Timestamp.from(now.plus(OtpRules.TTL)),next=Timestamp.from(now.plus(OtpRules.COOLDOWN));
            boolean fresh=old==null||!now.isBefore(old.window.plus(OtpRules.WINDOW));
            Timestamp window=Timestamp.from(fresh?now:old.window);
            int sends=fresh?1:old.sends+1;
            if(old==null){
                jdbc.update("insert into email_challenges(challenge_id,email,purpose,code_digest,expires_at,next_send_at,window_start,send_count,attempts_left,consumed,full_name,password_hash,phone,address,user_id,user_version) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id,email,purpose,digest,expiry,next,window,sends,OtpRules.MAX_ATTEMPTS,false,name,hash,phone,address,uid,version);
            }else{
                int n=jdbc.update("update email_challenges set challenge_id=?,code_digest=?,expires_at=?,next_send_at=?,window_start=?,send_count=?,attempts_left=?,consumed=?,full_name=?,password_hash=?,phone=?,address=?,user_id=?,user_version=? where challenge_id=? and next_send_at<=?",
                    id,digest,expiry,next,window,sends,OtpRules.MAX_ATTEMPTS,false,name,hash,phone,address,uid,version,old.id,Timestamp.from(now));
                if(n!=1)throw new IllegalArgumentException("Yêu cầu đang được xử lý, vui lòng đợi.");
            }
            return new Issued(id,email,code,purpose);
        });}catch(DataIntegrityViolationException ex){throw new IllegalArgumentException("Yêu cầu đang được xử lý, vui lòng đợi.");}
    }
    private String deliver(Issued issue){
        try{mail.otp(issue.email,issue.code,issue.purpose);return issue.id;}
        catch(RuntimeException ex){
            jdbc.update("update email_challenges set consumed=?,password_hash=null,full_name=null,phone=null,address=null where challenge_id=?",true,issue.id);
            throw new IllegalStateException("Không gửi được Email. Kiểm tra SMTP, sau đó yêu cầu mã mới.");
        }
    }
    public String resend(String id,String purpose){
        requireMail();
        if(id==null)return UUID.randomUUID().toString();
        Row row=get(" where challenge_id=? and purpose=?",id,purpose);
        if(row==null||row.consumed||!Instant.now().isBefore(row.window.plus(Duration.ofHours(24)))){if(RESET.equals(purpose))return UUID.randomUUID().toString();throw new IllegalArgumentException("Yêu cầu đã kết thúc. Vui lòng đăng ký lại.");}
        try{return deliver(issue(row.email,purpose,row.fullName,row.passwordHash,row.phone,row.address,row.userId,row.userVersion));}
        catch(IllegalArgumentException ex){if(RESET.equals(purpose))return id;throw ex;}
    }
    public boolean verify(String id,String purpose,String code,String newPassword){
        if(id==null)return false;
        if(RESET.equals(purpose))validatePassword(newPassword);
        return Boolean.TRUE.equals(tx.execute(status->{
            Row row=get(" where challenge_id=? and purpose=?",id,purpose);
            Instant now=Instant.now();
            if(row==null||!OtpRules.usable(now,row.expires,row.attempts,row.consumed))return false;
            if(!rules.matches(row.digest,row.id,row.purpose,row.email,code)){
                jdbc.update("update email_challenges set attempts_left=attempts_left-1 where challenge_id=? and consumed=? and attempts_left>0",row.id,false);
                return false;
            }
            if(jdbc.update("update email_challenges set consumed=?,password_hash=null,full_name=null,phone=null,address=null where challenge_id=? and consumed=? and attempts_left>0 and expires_at>?",true,row.id,false,Timestamp.from(now))!=1)return false;
            if(REGISTER.equals(purpose)){
                if(row.passwordHash==null||users.findByEmail(row.email).isPresent())return false;
                User user=new User();user.setFullName(row.fullName);user.setEmail(row.email);user.setPassword(row.passwordHash);
                user.setPhone(row.phone);user.setAddress(row.address);user.setRole("USER");user.setIsActive(true);
                user.setEmailVerifiedAt(LocalDateTime.now(ZoneOffset.UTC));users.saveAndFlush(user);
            }else if(RESET.equals(purpose)){
                var user=users.findByIdForUpdate(row.userId).orElse(null);
                if(user==null||!Boolean.TRUE.equals(user.getIsActive())||!"USER".equals(user.getRole())||!row.email.equalsIgnoreCase(user.getEmail())||!Objects.equals(row.userVersion,user.getSessionVersion()))return false;
                user.setPassword(passwords.encode(newPassword));user.setEmailVerifiedAt(LocalDateTime.now(ZoneOffset.UTC));
                user.setSessionVersion(Math.addExact(user.getSessionVersion(),1));users.save(user);
                events.publishEvent(new SocketRevocation.AccountChanged(user.getId()));
            }else return false;
            return true;
        }));
    }
    private void validatePassword(String p){
        if(p==null||p.length()<6||p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72||!p.matches(".*[A-Za-z].*"))
            throw new IllegalArgumentException("Mật khẩu cần ít nhất 6 ký tự, có chữ cái, tối đa 72 byte UTF-8.");
    }
}
