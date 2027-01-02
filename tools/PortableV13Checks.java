import com.group4.ecommerceplatform.services.mail.OtpRules;
import com.group4.ecommerceplatform.services.admin.impl.SpecificationRules;
import java.time.*;
import java.sql.*;
import java.util.*;

public class PortableV13Checks {
    static int n;
    static void check(String name,boolean condition){if(!condition)throw new AssertionError(name);System.out.println("PASS "+name);n++;}
    static void reject(String name,Runnable r){try{r.run();throw new AssertionError(name);}catch(IllegalArgumentException e){check(name,true);}}
    public static void main(String[] args)throws Exception{
        byte[] key=new byte[32];new java.security.SecureRandom().nextBytes(key);
        var rules=new OtpRules(key);String id=UUID.randomUUID().toString(), email="test@example.invalid",code="012345";
        String digest=rules.digest(id,"REGISTER",email,code);
        check("HMAC SHA256 hex",digest.matches("[0-9a-f]{64}"));
        check("valid OTP",rules.matches(digest,id,"REGISTER",email,code));
        check("leading zero preserved",!rules.matches(digest,id,"REGISTER",email,"12345"));
        check("wrong code",!rules.matches(digest,id,"REGISTER",email,"012346"));
        check("different challenge",!rules.matches(digest,UUID.randomUUID().toString(),"REGISTER",email,code));
        check("different purpose",!rules.matches(digest,id,"RESET",email,code));
        check("different email",!rules.matches(digest,id,"REGISTER","other@example.invalid",code));
        check("no null code",!rules.matches(digest,id,"REGISTER",email,null));
        check("non-digit rejected",!rules.matches(digest,id,"REGISTER",email,"01234a"));
        byte[] second=key.clone();second[0]^=1;
        check("different secret",!new OtpRules(second).matches(digest,id,"REGISTER",email,code));
        reject("short secret refused",()->new OtpRules(new byte[31]));
        check("100 generated OTP format",java.util.stream.IntStream.range(0,100).allMatch(i->OtpRules.generate().matches("[0-9]{6}")));
        var now=Instant.parse("2027-01-02T00:00:00Z");var expires=now.plus(OtpRules.TTL);
        check("fresh OTP usable",OtpRules.usable(now,expires,5,false));
        check("expired at boundary",!OtpRules.usable(expires,expires,5,false));
        check("expired after boundary",!OtpRules.usable(expires.plusSeconds(1),expires,5,false));
        check("consumed OTP unusable",!OtpRules.usable(now,expires,5,true));
        check("zero attempts",!OtpRules.usable(now,expires,0,false));
        check("cooldown blocks resend",!OtpRules.canSend(now,now.plusSeconds(60),now,1));
        check("cooldown boundary",OtpRules.canSend(now.plusSeconds(60),now.plusSeconds(60),now,1));
        check("hourly cap",!OtpRules.canSend(now.plusSeconds(300),now.plusSeconds(60),now,5));
        check("new hourly window",OtpRules.canSend(now.plusSeconds(3600),now.plusSeconds(60),now,5));
        SpecificationRules.validate("CPU","socket","AM5");check("CPU socket valid",true);
        SpecificationRules.validate("CPU","ram_type","DDR4, DDR5");check("CPU multiple RAM standards",true);
        SpecificationRules.validate("MAINBOARD","m2_slots","0");check("zero M2 slots valid",true);
        SpecificationRules.validate("CPU","boost_clock","5.4");check("decimal clocks valid",true);
        reject("CPU cannot declare PSU wattage",()->SpecificationRules.validate("CPU","psu_wattage","750"));
        reject("negative GPU length",()->SpecificationRules.validate("GPU","gpu_length_mm","-5"));
        reject("dimension text",()->SpecificationRules.validate("CASE","max_gpu_length_mm","long"));
        reject("non-integer RAM capacity",()->SpecificationRules.validate("RAM","capacity_gb","1.5"));
        reject("invalid RAM type",()->SpecificationRules.validate("RAM","ram_type","XYZ"));
        reject("malformed socket",()->SpecificationRules.validate("CPU","socket","<html>"));
        SpecificationRules.validate("CPU","custom_description","Custom");check("custom descriptive key retained",true);
        if(args.length>0){
            try(Connection db=DriverManager.getConnection(args[0],"sa","")){
                try(var stmt=db.createStatement();var rs=stmt.executeQuery("select c.code,s.spec_key,s.spec_value from product_specifications s join products p on p.id=s.product_id join categories c on c.id=p.category_id")){
                    int rows=0;while(rs.next()){SpecificationRules.validate(rs.getString(1),rs.getString(2),rs.getString(3));rows++;}
                    check("all "+rows+" seed specifications pass category/type rules",rows>0);
                }
                db.setAutoCommit(false);
                try(var q=db.prepareStatement("insert into email_challenges(challenge_id,email,purpose,code_digest,expires_at,next_send_at,window_start,send_count,attempts_left,consumed) values(?,?,?,?,?,?,?,?,?,?)")){
                    q.setString(1,id);q.setString(2,email);q.setString(3,"REGISTER");q.setString(4,digest);q.setTimestamp(5,Timestamp.from(expires));q.setTimestamp(6,Timestamp.from(now.plusSeconds(60)));q.setTimestamp(7,Timestamp.from(now));q.setInt(8,1);q.setInt(9,5);q.setBoolean(10,false);check("challenge schema inserts hashed code",q.executeUpdate()==1);
                    try{q.setString(1,UUID.randomUUID().toString());q.executeUpdate();throw new AssertionError("duplicate scope allowed");}catch(SQLException e){check("unique email/purpose",true);}
                }
                try(var q=db.prepareStatement("update email_challenges set consumed=true where challenge_id=? and consumed=false and attempts_left>0")){
                    q.setString(1,id);check("atomic claim consumes once",q.executeUpdate()==1);check("replay SQL consumes zero rows",q.executeUpdate()==0);
                }
                try(var s=db.createStatement()){
                    check("outbox insert foreign key valid",s.executeUpdate("insert into email_outbox(order_id,recipient,subject,body,state,attempts,next_attempt_at,created_at) select min(id),'test@example.invalid','test','body','PENDING',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP from orders")==1);
                    try(var rs=s.executeQuery("select count(*) from email_outbox")){rs.next();check("outbox row visible in transaction",rs.getInt(1)==1);}
                }
                db.rollback();
                try(var s=db.createStatement();var rs=s.executeQuery("select count(*) from email_outbox")){rs.next();check("outbox rolled back",rs.getInt(1)==0);}
                try(var s=db.createStatement();var rs=s.executeQuery("select count(*) from email_challenges")){rs.next();check("challenge rollback",rs.getInt(1)==0);}
                try(var s=db.createStatement();var rs=s.executeQuery("select shipping_status,count(*) from orders group by shipping_status")){
                    int total=0;while(rs.next())total+=rs.getInt(2);check("status group counts all seed orders",total==5);
                }
            }
        }
        System.out.println("Portable V1.3 checks passed: "+n);
    }
}
