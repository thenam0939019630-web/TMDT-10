import com.group4.ecommerceplatform.services.competitive.CompetitiveRules;
import com.group4.ecommerceplatform.services.competitive.RecommendationRules;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
public class PortableV15Checks {
 static int n;
 static BigDecimal bd(String value){return new BigDecimal(value);}
 static void pass(String desc,boolean ok){if(!ok)throw new AssertionError(desc);n++;System.out.println("PASS "+desc);}
 static void reject(String desc,Runnable action){try{action.run();throw new AssertionError(desc);}catch(IllegalArgumentException e){pass(desc,true);}}
 public static void main(String[] args){
  var now=LocalDateTime.of(2027,1,2,14,0);
  CompetitiveRules.campaign("BATTLE",bd("50000"),3,10,bd("3490000"),bd("3200000"),now.minusHours(1),now.plusDays(1),now);pass("valid battle",true);
  CompetitiveRules.campaign("FLASH",bd("50000"),1,10,bd("3490000"),bd("3200000"),now.minusHours(1),now.plusDays(1),now);pass("valid flash",true);
  reject("floor protects campaign",()->CompetitiveRules.campaign("BATTLE",bd("100000"),3,10,bd("3490000"),bd("3200000"),now,now.plusDays(1),now));
  reject("invalid quota",()->CompetitiveRules.campaign("BATTLE",bd("10000"),3,0,bd("3490000"),bd("3200000"),now,now.plusDays(1),now));
  reject("invalid target",()->CompetitiveRules.campaign("BATTLE",bd("10000"),31,1,bd("3490000"),bd("3200000"),now,now.plusDays(1),now));
  reject("flash must have 1 step",()->CompetitiveRules.campaign("FLASH",bd("10000"),2,1,bd("3490000"),bd("3200000"),now,now.plusDays(1),now));
  reject("invalid expiry",()->CompetitiveRules.campaign("FLASH",bd("10000"),1,1,bd("3490000"),bd("3200000"),now,now,now));
  reject("invalid amount",()->CompetitiveRules.campaign("FLASH",bd("0.5"),1,1,bd("3490000"),bd("3200000"),now,now.plusDays(1),now));
  pass("active at start",CompetitiveRules.active(true,now,now.plusHours(1),now));
  pass("inactive at end",!CompetitiveRules.active(true,now.minusHours(1),now,now));
  pass("disabled campaign",!CompetitiveRules.active(false,now.minusHours(1),now.plusHours(1),now));
  pass("battle max 24h",CompetitiveRules.expiry("BATTLE",now.plusDays(3),now).equals(now.plusHours(24)));
  pass("battle bounded by campaign",CompetitiveRules.expiry("BATTLE",now.plusHours(2),now).equals(now.plusHours(2)));
  pass("flash ends with campaign",CompetitiveRules.expiry("FLASH",now.plusDays(3),now).equals(now.plusDays(3)));
  pass("fixed reward",CompetitiveRules.reward(bd("50000"),3).compareTo(bd("150000"))==0);
  CompetitiveRules.support(1,2,0,3,now.plusHours(1),now);pass("valid helper",true);
  reject("self help rejected",()->CompetitiveRules.support(1,1,0,3,now.plusHours(1),now));
  reject("completed battle rejected",()->CompetitiveRules.support(1,2,3,3,now.plusHours(1),now));
  reject("expired battle rejected",()->CompetitiveRules.support(1,2,0,3,now,now));
  var price=Map.of(7,bd("3490000"));
  CompetitiveRules.scoped(1,7,bd("3200000"),bd("150000"),1,price);pass("eligible private coupon",true);
  reject("foreign account rejected",()->CompetitiveRules.scoped(1,7,bd("3200000"),bd("150000"),2,price));
  reject("anonymous rejected",()->CompetitiveRules.scoped(1,7,bd("3200000"),bd("150000"),null,price));
  reject("wrong SKU rejected",()->CompetitiveRules.scoped(1,8,bd("3200000"),bd("150000"),1,price));
  reject("price floor checked against current one unit",()->CompetitiveRules.scoped(1,7,bd("3400000"),bd("150000"),1,price));
  pass("reserved prefix normalized",CompetitiveRules.special(" pcg15-xyz "));
  pass("normal voucher unchanged",!CompetitiveRules.special("SALE"));
  reject("invalid budget",()->CompetitiveRules.validBudget(BigDecimal.ZERO));
  reject("budget cap",()->CompetitiveRules.validBudget(bd("1000000001")));
  var cpu=Map.of("socket","AM5","ram_type","DDR5","cores_threads","6 / 12");
  var mb=Map.of("socket","AM5","ram_type","DDR5");var ram=Map.of("ram_type","DDR5","capacity_gb","32");
  pass("valid platform",RecommendationRules.platform(cpu,mb,ram));
  pass("wrong socket",!RecommendationRules.platform(cpu,Map.of("socket","LGA1700","ram_type","DDR5"),ram));
  pass("wrong DDR",!RecommendationRules.platform(cpu,mb,Map.of("ram_type","DDR4")));
  pass("unknown critical spec rejected",!RecommendationRules.platform(cpu,mb,Map.of()));
  pass("CPU cores parsed",RecommendationRules.metric("CPU",cpu)==6);
  pass("RAM capacity parsed",RecommendationRules.metric("RAM",ram)==32);
  pass("GPU VRAM parsed",RecommendationRules.metric("GPU",Map.of("vram","12"))==12);
  pass("unknown specs are zero",RecommendationRules.metric("GPU",Map.of())==0);
  pass("no fake improvement",RecommendationRules.score("WORK","CPU",8,8)==0);
  pass("gaming prioritizes GPU",RecommendationRules.score("GAMING","GPU",8,16)>RecommendationRules.score("GAMING","RAM",16,32));
  pass("work prioritizes RAM",RecommendationRules.score("WORK","RAM",16,32)>RecommendationRules.score("WORK","GPU",8,16));
  reject("invalid goal",()->RecommendationRules.weight("HACK","CPU"));
  System.out.println("Portable V1.5 checks passed: "+n);
 }
}
