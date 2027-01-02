import com.group4.ecommerceplatform.services.client.QuoteCodec;
import java.time.*;
import java.math.*;
import java.util.*;
public class PortableV12Checks{
 static int n;
 static void check(String name,boolean condition){if(!condition)throw new AssertionError(name);System.out.println("PASS "+name);n++;}
 static void reject(String name,Runnable r){try{r.run();throw new AssertionError(name);}catch(IllegalArgumentException ex){check(name,true);}}
 public static void main(String[] args){
  Clock c=Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"),ZoneOffset.UTC);
  byte[] key=new byte[32];new java.security.SecureRandom().nextBytes(key);
  var q=new QuoteCodec(key,c);String nonce=UUID.randomUUID().toString();
  var a=new QuoteCodec.Line(1,2,new BigDecimal("100.00"));var b=new QuoteCodec.Line(2,1,new BigDecimal("200"));
  var lines=List.of(a,b);var discount=new BigDecimal("10");var fee=new BigDecimal("30");
  String tok=q.issue(4,nonce,lines,"TEST",discount,fee);
  q.verify(tok,4,nonce,List.of(b,a)," test ",discount,fee);check("valid signature and stable line ordering",true);
  reject("foreign customer",()->q.verify(tok,5,nonce,lines,"TEST",discount,fee));
  reject("different order token",()->q.verify(tok,4,UUID.randomUUID().toString(),lines,"TEST",discount,fee));
  reject("equal-total basket substitution",()->q.verify(tok,4,nonce,List.of(new QuoteCodec.Line(3,4,new BigDecimal("100"))),"TEST",discount,fee));
  reject("coupon replacement",()->q.verify(tok,4,nonce,lines,"OTHER",discount,fee));
  reject("discount change",()->q.verify(tok,4,nonce,lines,"TEST",BigDecimal.ZERO,fee));
  reject("shipping fee change",()->q.verify(tok,4,nonce,lines,"TEST",discount,BigDecimal.ZERO));
  reject("expired at ten minutes",()->new QuoteCodec(key,Clock.offset(c,Duration.ofMinutes(10))).verify(tok,4,nonce,lines,"TEST",discount,fee));
  reject("tampered HMAC",()->q.verify(tok.substring(0,tok.length()-1)+(tok.endsWith("0")?"1":"0"),4,nonce,lines,"TEST",discount,fee));
  check("unambiguous request fingerprint",!QuoteCodec.digest("ab","c").equals(QuoteCodec.digest("a","bc")));
  System.out.println("Portable checks passed: "+n);
 }
}
