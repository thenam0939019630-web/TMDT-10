package com.group4.ecommerceplatform.services.client;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class QuoteCodec {
    public record Line(int productId, int quantity, BigDecimal unitPrice) {}
    private final byte[] secret;
    private final Clock clock;
    public QuoteCodec(byte[] secret, Clock clock) {
        if(secret==null || secret.length<32) throw new IllegalArgumentException("Quote key too short");
        this.secret=secret.clone(); this.clock=Objects.requireNonNull(clock);
    }
    public static String digest(String... fields) {
        try {
            var md=MessageDigest.getInstance("SHA-256");
            for(String field:fields) {
                byte[] bytes=(field==null?"":field).getBytes(StandardCharsets.UTF_8);
                md.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());md.update(bytes);
            }
            return HexFormat.of().formatHex(md.digest());
        }catch(Exception ex){throw new IllegalStateException(ex);}
    }
    public static String coupon(String s){return s==null?"":s.trim().toUpperCase(Locale.ROOT);}
    private static String money(BigDecimal x){return x.stripTrailingZeros().toPlainString();}
    private static String basket(List<Line> lines) {
        return lines.stream().sorted(Comparator.comparingInt(Line::productId))
            .map(l->l.productId()+":"+l.quantity()+":"+money(l.unitPrice())).reduce("",(a,b)->a+";"+b);
    }
    private String mac(String payload){
        try{
            Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        }catch(Exception ex){throw new IllegalStateException(ex);}
    }
    private String data(int user,String nonce,List<Line> lines,String coupon,BigDecimal discount,BigDecimal fee,long exp){
        return exp+"."+digest(Integer.toString(user),nonce,basket(lines),coupon(coupon),money(discount),money(fee));
    }
    public String issue(int user,String nonce,List<Line> lines,String coupon,BigDecimal discount,BigDecimal fee){
        UUID.fromString(nonce);
        String payload=data(user,nonce,lines,coupon,discount,fee,clock.instant().getEpochSecond()+600);
        return payload+"."+mac(payload);
    }
    public void verify(String token,int user,String nonce,List<Line> lines,String coupon,BigDecimal discount,BigDecimal fee){
        try{
            if(token==null || token.length()>200)throw new IllegalArgumentException();
            var parts=token.split("\\.",-1);
            if(parts.length!=3)throw new IllegalArgumentException();
            long exp=Long.parseLong(parts[0]), now=clock.instant().getEpochSecond();
            if(exp<=now || exp>now+600)throw new IllegalArgumentException();
            String expected=data(user,nonce,lines,coupon,discount,fee,exp);
            String candidate=expected+"."+mac(expected);
            if(!MessageDigest.isEqual(candidate.getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)))throw new IllegalArgumentException();
        }catch(RuntimeException ex){throw new IllegalArgumentException("Báo giá hết hạn hoặc giỏ hàng/khuyến mãi đã đổi. Vui lòng tải lại checkout.");}
    }
}
