package com.group4.ecommerceplatform.services.mail;

import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class OtpRules {
    public static final int MAX_ATTEMPTS=5, MAX_SENDS=5;
    public static final Duration TTL=Duration.ofMinutes(5), COOLDOWN=Duration.ofSeconds(60), WINDOW=Duration.ofHours(1);
    private static final SecureRandom RANDOM=new SecureRandom();
    private final byte[] key;
    public OtpRules(byte[] key){if(key==null||key.length<32)throw new IllegalArgumentException("OTP secret must be at least 32 bytes");this.key=key.clone();}
    public static String generate(){return String.format(java.util.Locale.ROOT,"%06d",RANDOM.nextInt(1_000_000));}
    public String digest(String id,String purpose,String email,String code){
        try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((id+"\n"+purpose+"\n"+email+"\n"+code).getBytes(StandardCharsets.UTF_8)));
        }catch(GeneralSecurityException e){throw new IllegalStateException(e);}
    }
    public boolean matches(String expected,String id,String purpose,String email,String code){
        return code!=null && code.matches("[0-9]{6}") && expected!=null &&
            MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),digest(id,purpose,email,code).getBytes(StandardCharsets.US_ASCII));
    }
    public static boolean usable(Instant now,Instant expires,int attempts,boolean consumed){return !consumed&&attempts>0&&now.isBefore(expires);}
    public static boolean canSend(Instant now,Instant next,Instant window,int sends){
        return !now.isBefore(next)&&(!now.isBefore(window.plus(WINDOW))||sends<MAX_SENDS);
    }
}
