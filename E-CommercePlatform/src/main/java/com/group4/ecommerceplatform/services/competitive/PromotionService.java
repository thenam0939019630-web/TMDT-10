package com.group4.ecommerceplatform.services.competitive;
import com.group4.ecommerceplatform.entities.Coupon;
import com.group4.ecommerceplatform.repositories.CouponRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PromotionService {
    private final JdbcTemplate db;
    private final CouponRepository coupons;
    public PromotionService(JdbcTemplate db,CouponRepository coupons){this.db=db;this.coupons=coupons;}
    public record Campaign(int id,String kind,int productId,String product,String title,BigDecimal price,int stock,BigDecimal step,int target,BigDecimal floor,int quota,int claimed,int issued,int redeemed,LocalDateTime starts,LocalDateTime ends,boolean enabled) {
        public BigDecimal maxDiscount(){return CompetitiveRules.reward(step,target);}
        public BigDecimal offerPrice(){return price.subtract(maxDiscount());}
        public long secondsLeft(){return Math.max(0,java.time.Duration.between(LocalDateTime.now(),ends).getSeconds());}
        public boolean claimable(){return enabled&&claimed<quota&&stock>0&&offerPrice().compareTo(floor)>=0&&CompetitiveRules.active(enabled,starts,ends,LocalDateTime.now());}
    }
    public record Claim(String token,int campaignId,int owner,int helpers,LocalDateTime expires,Integer couponId){}
    public record Battle(String token,Campaign campaign,int helpers,LocalDateTime expires,boolean owner,boolean canSupport,String coupon,boolean ready){
        public long secondsLeft(){return Math.max(0,java.time.Duration.between(LocalDateTime.now(),expires).getSeconds());}
        public BigDecimal unlockedDiscount(){return "FLASH".equals(campaign.kind())?campaign.maxDiscount():CompetitiveRules.reward(campaign.step(),helpers);}
    }
    private static final String SELECT="select c.*,p.name as product_name,p.price,p.stock_quantity,(select count(*) from competitive_claims k where k.campaign_id=c.id and k.coupon_id is not null) as issued_count,(select count(*) from competitive_claims k join coupons v on v.id=k.coupon_id where k.campaign_id=c.id and v.used_count>0) as redeemed_count from competitive_campaigns c join products p on p.id=c.product_id ";
    private List<Campaign> query(String suffix,Object...args){return db.query(SELECT+suffix,(r,n)->new Campaign(r.getInt("id"),r.getString("kind"),r.getInt("product_id"),r.getString("product_name"),r.getString("title"),r.getBigDecimal("price"),r.getInt("stock_quantity"),r.getBigDecimal("step_discount"),r.getInt("target_helpers"),r.getBigDecimal("price_floor"),r.getInt("claim_limit"),r.getInt("claimed_count"),r.getInt("issued_count"),r.getInt("redeemed_count"),r.getTimestamp("starts_at").toLocalDateTime(),r.getTimestamp("ends_at").toLocalDateTime(),r.getBoolean("enabled")),args);}
    private Campaign campaign(int id){return query("where c.id=?",id).stream().findFirst().orElseThrow(()->new IllegalArgumentException("Không tìm thấy chiến dịch."));}
    private Claim claim(String token){return db.query("select * from competitive_claims where token=?",(r,n)->new Claim(r.getString("token"),r.getInt("campaign_id"),r.getInt("owner_id"),r.getInt("helpers"),r.getTimestamp("expires_at").toLocalDateTime(),(Integer)r.getObject("coupon_id")),token).stream().findFirst().orElseThrow(()->new IllegalArgumentException("Không tìm thấy thử thách."));}
    private boolean verified(Integer user){return user!=null&&db.queryForObject("select count(*) from users where id=? and is_active=TRUE and role='USER' and email_verified_at is not null",Integer.class,user)==1;}
    private void requireVerified(int user){if(!verified(user))throw new IllegalArgumentException("Cần tài khoản khách hàng đã xác minh Email.");}
    private void requireProduct(Campaign c){if(db.queryForObject("select count(*) from products p join categories cat on cat.id=p.category_id join brands b on b.id=p.brand_id where p.id=? and p.is_active=TRUE and cat.is_active=TRUE and b.is_active=TRUE and p.stock_quantity>0 and p.price>=?",Integer.class,c.productId(),c.floor().add(c.maxDiscount()))!=1)throw new IllegalArgumentException("Sản phẩm không còn đủ điều kiện chiến dịch.");}
    private void lock(int campaignId){if(db.update("update competitive_campaigns set claimed_count=claimed_count where id=?",campaignId)!=1)throw new IllegalArgumentException("Không tìm thấy chiến dịch.");}
    public List<Campaign> list(boolean admin){return admin?query("order by c.id desc"):query("where c.enabled=TRUE and c.starts_at<=? and c.ends_at>? and p.is_active=TRUE and exists(select 1 from categories cat where cat.id=p.category_id and cat.is_active=TRUE) and exists(select 1 from brands b where b.id=p.brand_id and b.is_active=TRUE) order by c.ends_at",Timestamp.valueOf(LocalDateTime.now()),Timestamp.valueOf(LocalDateTime.now()));}
    public List<Map<String,Object>> owned(int user){return db.queryForList("select k.token,k.helpers,k.expires_at,c.kind,c.title,c.target_helpers,v.code,v.used_count,v.end_date from competitive_claims k join competitive_campaigns c on c.id=k.campaign_id left join coupons v on v.id=k.coupon_id where k.owner_id=? order by k.created_at desc",user);}
    @Transactional
    public void create(String kind,int productId,String title,BigDecimal step,int target,BigDecimal floor,int quota,LocalDateTime start,LocalDateTime end){
        if(title==null||title.isBlank()||title.length()>120)throw new IllegalArgumentException("Nhập tên chiến dịch (1–120 ký tự).");
        if("FLASH".equals(kind))target=1;
        var prices=db.query("select price from products where id=? and is_active=TRUE and stock_quantity>0",(r,n)->r.getBigDecimal(1),productId);
        if(prices.isEmpty())throw new IllegalArgumentException("Sản phẩm không khả dụng.");
        CompetitiveRules.campaign(kind,step,target,quota,prices.get(0),floor,start,end,LocalDateTime.now());
        db.update("insert into competitive_campaigns(kind,product_id,title,step_discount,target_helpers,price_floor,claim_limit,starts_at,ends_at,enabled) values(?,?,?,?,?,?,?,?,?,TRUE)",kind,productId,title.trim(),step,target,floor,quota,Timestamp.valueOf(start),Timestamp.valueOf(end));
    }
    @Transactional public void toggle(int id){lock(id);db.update("update competitive_campaigns set enabled=NOT enabled where id=?",id);}
    @Transactional
    public String join(int campaignId,int user){
        requireVerified(user);lock(campaignId);
        var existing=db.query("select token from competitive_claims where campaign_id=? and owner_id=?",(r,n)->r.getString(1),campaignId,user);
        if(!existing.isEmpty())return existing.getFirst();
        Campaign c=campaign(campaignId);LocalDateTime now=LocalDateTime.now();
        if(!CompetitiveRules.active(c.enabled(),c.starts(),c.ends(),now)||c.claimed()>=c.quota())throw new IllegalArgumentException("Chiến dịch đã hết hạn hoặc hết suất.");
        requireProduct(c);
        String token=UUID.randomUUID().toString();LocalDateTime expires=CompetitiveRules.expiry(c.kind(),c.ends(),now);
        db.update("update competitive_campaigns set claimed_count=claimed_count+1 where id=?",campaignId);
        db.update("insert into competitive_claims(token,campaign_id,owner_id,helpers,expires_at,created_at) values(?,?,?,?,?,?)",token,campaignId,user,0,Timestamp.valueOf(expires),Timestamp.valueOf(now));
        if("FLASH".equals(c.kind()))issue(c,claim(token),now);
        return token;
    }
    @Transactional
    public void support(String token,int user){
        requireVerified(user);Claim initial=claim(token);lock(initial.campaignId());Claim k=claim(token);Campaign c=campaign(k.campaignId());LocalDateTime now=LocalDateTime.now();
        if(!"BATTLE".equals(c.kind())||!CompetitiveRules.active(c.enabled(),c.starts(),c.ends(),now)||k.couponId()!=null)throw new IllegalArgumentException("Thử thách không còn mở.");
        CompetitiveRules.support(k.owner(),user,k.helpers(),c.target(),k.expires(),now);
        requireProduct(c);
        if(db.queryForObject("select count(*) from competitive_supports where token=? and helper_id=?",Integer.class,token,user)>0)throw new IllegalArgumentException("Bạn đã hỗ trợ thử thách này.");
        db.update("insert into competitive_supports(token,helper_id) values(?,?)",token,user);
        db.update("update competitive_claims set helpers=helpers+1 where token=?",token);
        Claim updated=claim(token);
        if(updated.helpers()==c.target())issue(c,updated,now);
    }
    private void issue(Campaign c,Claim k,LocalDateTime now){
        Coupon v=new Coupon();v.setCode(CompetitiveRules.PREFIX+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT));
        v.setDescription("Ưu đãi cá nhân "+c.kind());v.setDiscountType("FIXED");v.setDiscountValue(c.maxDiscount());
        v.setMinOrderAmount(BigDecimal.ZERO);v.setUsageLimit(1);v.setUsedCount(0);v.setStartDate(now);v.setEndDate(k.expires());v.setIsActive(true);
        v.setRestrictedUserId(k.owner());v.setRestrictedProductId(c.productId());v.setPriceFloor(c.floor());
        Coupon saved=coupons.saveAndFlush(v);db.update("update competitive_claims set coupon_id=? where token=? and coupon_id is null",saved.getId(),k.token());
    }
    public Battle view(String token,Integer user){
        Claim k=claim(token);Campaign c=campaign(k.campaignId());boolean owner=user!=null&&k.owner()==user;
        boolean can="BATTLE".equals(c.kind())&&!owner&&verified(user)&&k.couponId()==null&&LocalDateTime.now().isBefore(k.expires())&&CompetitiveRules.active(c.enabled(),c.starts(),c.ends(),LocalDateTime.now())
                &&db.queryForObject("select count(*) from competitive_supports where token=? and helper_id=?",Integer.class,token,user)==0;
        String code=owner&&k.couponId()!=null?coupons.findById(k.couponId()).map(Coupon::getCode).orElse(null):null;
        return new Battle(token,c,k.helpers(),k.expires(),owner,can,code,k.couponId()!=null);
    }
}
