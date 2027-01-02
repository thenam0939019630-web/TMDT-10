package com.group4.ecommerceplatform.services.competitive;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.mail.StoreMail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PriceAlertService {
    private final JdbcTemplate db;
    private final UserRepository users;
    private final StoreMail mail;
    public PriceAlertService(JdbcTemplate db,UserRepository users,StoreMail mail){this.db=db;this.users=users;this.mail=mail;}
    public List<Map<String,Object>> list(int user){return db.queryForList("select a.id,a.product_id,a.target_price,a.state,a.attempts,a.sent_at,p.name,p.price from price_alerts a join products p on p.id=a.product_id where a.user_id=? order by a.id desc",user);}
    @Transactional
    public void watch(int user,int product,BigDecimal target){
        var account=users.findByIdForUpdate(user).orElseThrow();
        if(!Boolean.TRUE.equals(account.getIsActive())||!"USER".equals(account.getRole())||account.getEmailVerifiedAt()==null)throw new IllegalArgumentException("Xác minh Email trước khi đăng ký theo dõi giá.");
        CompetitiveRules.validBudget(target);
        var prices=db.query("select p.price from products p join categories c on c.id=p.category_id join brands b on b.id=p.brand_id where p.id=? and p.is_active=TRUE and c.is_active=TRUE and b.is_active=TRUE",(r,n)->r.getBigDecimal(1),product);
        if(prices.isEmpty()||target.compareTo(prices.getFirst())>=0)throw new IllegalArgumentException("Mức mong muốn phải nhỏ hơn giá hiện tại của sản phẩm đang bán.");
        int count=db.update("update price_alerts set target_price=?,state='WATCHING',attempts=0,next_attempt_at=?,claim_id=null,sent_at=null where user_id=? and product_id=? and state<>'SENDING'",target,Timestamp.valueOf(LocalDateTime.now()),user,product);
        if(count==1)return;
        if(db.queryForObject("select count(*) from price_alerts where user_id=? and product_id=?",Integer.class,user,product)>0)throw new IllegalArgumentException("Đang gửi Email, thử lại sau.");
        if(db.queryForObject("select count(*) from price_alerts where user_id=?",Integer.class,user)>=50)throw new IllegalArgumentException("Tối đa 50 sản phẩm theo dõi trong tài khoản.");
        db.update("insert into price_alerts(user_id,product_id,target_price,state,attempts,next_attempt_at) values(?,?,?,'WATCHING',0,?)",user,product,target,Timestamp.valueOf(LocalDateTime.now()));
    }
    @Transactional
    public void cancel(int user,long id){
        if(db.update("update price_alerts set state='CANCELLED',claim_id=null where id=? and user_id=? and state<>'SENDING'",id,user)!=1)throw new IllegalArgumentException("Không tìm thấy theo dõi hoặc Email đang được gửi.");
    }
    private record Pending(long id,String email,String product,BigDecimal price,BigDecimal target,int attempts){}
    @Scheduled(fixedDelayString="${pcgear.price-alert.poll-ms:30000}",initialDelayString="${pcgear.price-alert.initial-delay-ms:30000}")
    public void sendPending(){
        if(!mail.available())return;
        var now=Timestamp.valueOf(LocalDateTime.now());
        db.update("update price_alerts set state='FAILED',claim_id=null where state='SENDING' and next_attempt_at<=? and attempts>=5",now);
        db.update("update price_alerts set state='WATCHING',claim_id=null where state='SENDING' and next_attempt_at<=? and attempts<5",now);
        var rows=db.query("select a.id,u.email,p.name,p.price,a.target_price,a.attempts from price_alerts a join users u on u.id=a.user_id join products p on p.id=a.product_id join categories c on c.id=p.category_id join brands b on b.id=p.brand_id where a.state='WATCHING' and a.attempts<5 and a.next_attempt_at<=? and u.is_active=TRUE and u.email_verified_at is not null and p.is_active=TRUE and c.is_active=TRUE and b.is_active=TRUE and p.stock_quantity>0 and p.price<=a.target_price order by a.id offset 0 rows fetch next 20 rows only",
                (r,n)->new Pending(r.getLong(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getBigDecimal(5),r.getInt(6)),now);
        for(var row:rows){
            String claim=UUID.randomUUID().toString();
            int n=db.update("update price_alerts set state='SENDING',attempts=attempts+1,next_attempt_at=?,claim_id=? where id=? and state='WATCHING' and target_price=? and attempts=? and next_attempt_at<=? and exists(select 1 from products p where p.id=price_alerts.product_id and p.is_active=TRUE and p.stock_quantity>0 and p.price<=price_alerts.target_price)",
                    Timestamp.valueOf(LocalDateTime.now().plusMinutes(2)),claim,row.id,row.target,row.attempts,Timestamp.valueOf(LocalDateTime.now()));
            if(n!=1)continue;
            try{
                var fresh=db.query("select a.id,u.email,p.name,p.price,a.target_price,a.attempts from price_alerts a join users u on u.id=a.user_id join products p on p.id=a.product_id join categories c on c.id=p.category_id join brands b on b.id=p.brand_id where a.id=? and a.claim_id=? and u.is_active=TRUE and u.email_verified_at is not null and p.is_active=TRUE and c.is_active=TRUE and b.is_active=TRUE and p.stock_quantity>0 and p.price<=a.target_price",
                        (r,i)->new Pending(r.getLong(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getBigDecimal(5),r.getInt(6)),row.id,claim);
                if(fresh.isEmpty()){
                    db.update("update price_alerts set state='WATCHING',attempts=attempts-1,claim_id=null,next_attempt_at=? where id=? and claim_id=?",Timestamp.valueOf(LocalDateTime.now().plusMinutes(1)),row.id,claim);continue;
                }
                var f=fresh.getFirst();
                mail.send(f.email,"PCGear Store – Sản phẩm bạn theo dõi đã giảm giá",f.product+" hiện có giá "+f.price.stripTrailingZeros().toPlainString()+" VND (mức mong muốn "+f.target.stripTrailingZeros().toPlainString()+" VND).\nGiá và tồn kho có thể thay đổi; xem lại trên website trước khi đặt hàng.\nĐây là cảnh báo một lần do bạn đăng ký.");
                db.update("update price_alerts set state='SENT',sent_at=?,claim_id=null where id=? and claim_id=?",Timestamp.valueOf(LocalDateTime.now()),row.id,claim);
            }catch(RuntimeException e){
                db.update("update price_alerts set state=?,next_attempt_at=?,claim_id=null where id=? and claim_id=?",row.attempts>=4?"FAILED":"WATCHING",Timestamp.valueOf(LocalDateTime.now().plusMinutes(row.attempts+1)),row.id,claim);
            }
        }
    }
}
