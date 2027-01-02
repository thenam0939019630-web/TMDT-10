package com.group4.ecommerceplatform.services.competitive;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
public final class CompetitiveRules {
    private CompetitiveRules(){}
    public static final String PREFIX="PCG15-";
    public static boolean special(String code){return code!=null&&code.trim().toUpperCase(Locale.ROOT).startsWith(PREFIX);}
    public static void campaign(String kind,BigDecimal reduction,int helpers,int quota,BigDecimal price,BigDecimal floor,LocalDateTime start,LocalDateTime end,LocalDateTime now){
        if(!Set.of("BATTLE","FLASH").contains(kind)||reduction==null||floor==null||price==null||reduction.signum()<=0||floor.signum()<=0
            ||reduction.scale()>0||floor.scale()>0||quota<1||quota>10000||helpers<1||helpers>30||("FLASH".equals(kind)&&helpers!=1)
            ||start==null||end==null||!end.isAfter(start)||!end.isAfter(now)||end.isAfter(now.plusDays(30))||end.isAfter(start.plusDays(30)))
            throw new IllegalArgumentException("Cấu hình chiến dịch không hợp lệ (1–30 lượt, 1–10.000 suất, tối đa 30 ngày, VND nguyên).");
        if(price.subtract(reduction.multiply(BigDecimal.valueOf(helpers))).compareTo(floor)<0)
            throw new IllegalArgumentException("Mức giảm vượt giới hạn giá sàn.");
    }
    public static boolean active(boolean enabled,LocalDateTime start,LocalDateTime end,LocalDateTime now){
        return enabled&&!now.isBefore(start)&&now.isBefore(end);
    }
    public static LocalDateTime expiry(String kind,LocalDateTime end,LocalDateTime now){
        return "BATTLE".equals(kind)&&end.isAfter(now.plusHours(24))?now.plusHours(24):end;
    }
    public static BigDecimal reward(BigDecimal perStep,int helpers){return perStep.multiply(BigDecimal.valueOf(helpers));}
    public static void scoped(Integer owner,Integer product,BigDecimal floor,BigDecimal discount,Integer user,Map<Integer,BigDecimal> unitPrices){
        if(owner==null||product==null||floor==null||discount==null||!owner.equals(user))throw new IllegalArgumentException("Mã ưu đãi chỉ dành cho chủ sở hữu.");
        BigDecimal price=unitPrices==null?null:unitPrices.get(product);
        if(price==null)throw new IllegalArgumentException("Giỏ hàng phải có đúng sản phẩm của chiến dịch.");
        if(price.subtract(discount).compareTo(floor)<0)throw new IllegalArgumentException("Giá sản phẩm đã thay đổi, không còn đủ điều kiện giá sàn.");
    }
    public static void support(int owner,int helper,int count,int target,LocalDateTime expires,LocalDateTime now){
        if(owner==helper)throw new IllegalArgumentException("Không thể tự chém giá.");
        if(count>=target||!now.isBefore(expires))throw new IllegalArgumentException("Thử thách đã kết thúc.");
    }
    public static BigDecimal validBudget(BigDecimal budget){
        if(budget==null||budget.signum()<=0||budget.compareTo(new BigDecimal("1000000000"))>0||budget.scale()>0)throw new IllegalArgumentException("Ngân sách phải là VND nguyên, 1–1.000.000.000.");
        return budget;
    }
}
