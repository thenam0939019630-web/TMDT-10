import com.group4.ecommerceplatform.bank.VietQrPayload;
import com.group4.ecommerceplatform.services.payment.PaymentMethods;
import java.math.BigDecimal;
public class PortableV16Checks {
 static int n;
 static void check(String s,boolean ok){if(!ok)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 static void bad(String s,Runnable r){try{r.run();}catch(RuntimeException e){check(s,true);return;}throw new AssertionError(s);}
 public static void main(String[] args){
  check("only two methods",PaymentMethods.METHODS.size()==2);
  check("bank normalization",PaymentMethods.normalize("bank_transfer").equals("BANK_TRANSFER"));
  for(String retired:new String[]{"MOMO","MOMO_PERSONAL","SIMULATED","unknown"}) bad("reject "+retired,()->PaymentMethods.normalize(retired));
  String payload=VietQrPayload.payload("999999","0000000000",new BigDecimal("123456"),"PCGEAR42");
  check("amount and memo",payload.contains("5406123456")&&payload.contains("0808PCGEAR42"));
  int crc=65535;
  for(char ch:payload.substring(0,payload.length()-4).toCharArray())for(int i=7;i>=0;i--){int bit=((crc>>>15)^(ch>>>i))&1;crc=(crc<<1)&65535;if(bit==1)crc^=4129;}
  check("independent CRC16",payload.endsWith("%04X".formatted(crc)));
  bad("zero rejected",()->VietQrPayload.payload("999999","0000000000",BigDecimal.ZERO,"PCGEAR42"));
  bad("fraction rejected",()->VietQrPayload.payload("999999","0000000000",new BigDecimal("1.5"),"PCGEAR42"));
  bad("bad bank BIN rejected",()->VietQrPayload.payload("ABCDEF","0000000000",BigDecimal.ONE,"PCGEAR42"));
  bad("bad account rejected",()->VietQrPayload.payload("999999","abc",BigDecimal.ONE,"PCGEAR42"));
  bad("bad reference rejected",()->VietQrPayload.payload("999999","0000000000",BigDecimal.ONE,"OTHER42"));
  bad("too large amount rejected",()->VietQrPayload.payload("999999","0000000000",new BigDecimal("10000000000000"),"PCGEAR42"));
  System.out.println("Portable V1.6 checks passed: "+n+" (QR payload only, not gateway or PNG runtime)");
 }
}
