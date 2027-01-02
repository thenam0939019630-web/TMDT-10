package com.group4.ecommerceplatform;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.client.*;
import com.group4.ecommerceplatform.services.competitive.*;
import com.group4.ecommerceplatform.services.mail.StoreMail;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:PCGearV15;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1","pcgear.price-alert.initial-delay-ms=3600000"})
@ActiveProfiles("h2")
class V15CompetitiveIntegrationTests {
    @Autowired PromotionService promos;
    @Autowired SmartRecommendationService smart;
    @Autowired PriceAlertService alerts;
    @Autowired CouponClientService coupons;
    @Autowired OrderService orders;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate db;
    @Autowired WebApplicationContext web;
    @Autowired @Qualifier("clientCartService") CartService cart;
    @MockitoBean StoreMail mail;
    int a,b,c;
    @BeforeEach void prepare(){
        a=users.findByEmail("khach1@pcgear.vn").orElseThrow().getId();
        b=users.findByEmail("khach2@pcgear.vn").orElseThrow().getId();
        c=users.findByEmail("khach3@pcgear.vn").orElseThrow().getId();
        db.update("update users set email_verified_at=CURRENT_TIMESTAMP where id in (?,?,?)",a,b,c);
    }
    Product product(String sku){return products.findBySku(sku).orElseThrow();}
    int id(String sku){return product(sku).getId();}
    int campaign(String kind,Product p,int target,int quota){
        String title="V15-"+UUID.randomUUID();
        promos.create(kind,p.getId(),title,new BigDecimal("1000"),target,p.getPrice().subtract(new BigDecimal("100000")).setScale(0),quota,LocalDateTime.now().minusMinutes(1),LocalDateTime.now().plusHours(2));
        return promos.list(true).stream().filter(x->x.title().equals(title)).findFirst().orElseThrow().id();
    }
    List<QuoteCodec.Line> lines(Product p){return List.of(new QuoteCodec.Line(p.getId(),1,p.getPrice()));}
    @Test void battleRequiresUniqueHelpersAndIssuesPrivateSkuVoucher(){
        Product p=product("CPU-INT-13400F");
        int campaign=campaign("BATTLE",p,2,1);
        var token=promos.join(campaign,a);assertEquals(token,promos.join(campaign,a));
        assertThrows(IllegalArgumentException.class,()->promos.join(campaign,b));
        assertThrows(IllegalArgumentException.class,()->promos.support(token,a));
        promos.support(token,b);assertEquals(1,promos.view(token,a).helpers());assertNull(promos.view(token,a).coupon());
        assertThrows(IllegalArgumentException.class,()->promos.support(token,b));
        promos.support(token,c);String code=promos.view(token,a).coupon();assertNotNull(code);assertNull(promos.view(token,b).coupon());assertNull(promos.view(token,null).coupon());
        assertThrows(IllegalArgumentException.class,()->promos.support(token,c));
        assertFalse(coupons.previewCoupon(code,p.getPrice()).isValid());
        assertFalse(coupons.previewCouponForCart(code,p.getPrice(),b,lines(p)).isValid());
        assertFalse(coupons.previewCouponForCart(code,p.getPrice(),a,lines(product("RAM-KIN-16D4"))).isValid());
        assertTrue(coupons.previewCouponForCart(code,p.getPrice(),a,lines(p)).isValid());
        var item=new CartProduct();item.setProductId(p.getId());item.setQuantity(1);
        var order=orders.createOrderFromCart(users.findById(a).orElseThrow(),"V15-"+UUID.randomUUID(),List.of(item),p.getPrice(),"COD","123 Test street HCMC","0901234567",null,code);
        assertEquals(0,new BigDecimal("2000").compareTo(order.getDiscountAmount()));
        assertFalse(coupons.previewCouponForCart(code,p.getPrice(),a,lines(p)).isValid());
        orders.customerCancel(order.getId(),a,"Test cancel");
        assertTrue(coupons.previewCouponForCart(code,p.getPrice(),a,lines(p)).isValid());
    }
    @Test void flashQuotaAndExpiryAndFloor(){
        Product p=product("RAM-KIN-16D4");int id=campaign("FLASH",p,1,1);
        String token=promos.join(id,b);String code=promos.view(token,b).coupon();assertNotNull(code);
        assertThrows(IllegalArgumentException.class,()->promos.join(id,a));
        assertFalse(coupons.previewCouponForCart(code,new BigDecimal("1"),b,List.of(new QuoteCodec.Line(p.getId(),1,BigDecimal.ONE))).isValid());
        assertThrows(IllegalArgumentException.class,()->promos.support(token,a));
        promos.toggle(id);assertEquals(token,promos.join(id,b));
        assertTrue(coupons.previewCouponForCart(code,p.getPrice(),b,lines(p)).isValid());
        db.update("update coupons set start_date=?, end_date=? where code=?",java.sql.Timestamp.valueOf(LocalDateTime.now().minusHours(1)),java.sql.Timestamp.valueOf(LocalDateTime.now().minusMinutes(1)),code);
        assertFalse(coupons.previewCouponForCart(code,p.getPrice(),b,lines(p)).isValid());
    }
    @Test void priceAlertSendsOnlyWhenThresholdReachedAndCannotCancelForeign(){
        Product p=product("SSD-KIN-NV2500");BigDecimal previous=p.getPrice(),target=previous.subtract(new BigDecimal("1000")).setScale(0);
        assertThrows(IllegalArgumentException.class,()->alerts.watch(a,p.getId(),previous.setScale(0)));
        alerts.watch(a,p.getId(),target);
        long alertId=db.queryForObject("select id from price_alerts where user_id=? and product_id=?",Long.class,a,p.getId());
        assertThrows(IllegalArgumentException.class,()->alerts.cancel(b,alertId));
        when(mail.available()).thenReturn(true);clearInvocations(mail);
        alerts.sendPending();verify(mail,never()).send(eq("khach1@pcgear.vn"),anyString(),anyString());
        try{
            db.update("update products set price=? where id=?",target,p.getId());
            alerts.sendPending();alerts.sendPending();
            verify(mail,times(1)).send(eq("khach1@pcgear.vn"),contains("giảm giá"),contains(p.getName()));
            assertEquals("SENT",db.queryForObject("select state from price_alerts where id=?",String.class,alertId));
        }finally{db.update("update products set price=? where id=?",previous,p.getId());}
    }
    @Test void comboUsesRealCatalogAndAddsThreeValidatedItems(){
        BigDecimal budget=new BigDecimal("30000000");
        assertTrue(smart.combos(BigDecimal.ONE,"STUDY").isEmpty());
        var choices=smart.combos(budget,"WORK");assertFalse(choices.isEmpty());
        var combo=choices.getFirst();assertEquals(3,combo.parts().size());assertTrue(combo.total().compareTo(budget)<=0);
        assertThrows(IllegalArgumentException.class,()->smart.addCombo(c,id("CPU-AMD-7600"),id("MB-ASU-B760MD4"),id("RAM-KIN-16D4"),budget));
        cart.clearCart(c);
        assertEquals(3,smart.addCombo(c,combo.parts().get(0).id(),combo.parts().get(1).id(),combo.parts().get(2).id(),budget));
        assertEquals(3,cart.getCartItems(c).size());cart.clearCart(c);
    }
    @Test void upgradeFiltersBudgetAndIncompatibility(){
        var current=new HashMap<String,Integer>();current.put("CPU",id("CPU-INT-13400F"));current.put("MAINBOARD",id("MB-ASU-B760MD4"));current.put("RAM",id("RAM-KIN-16D4"));current.put("PSU",id("PSU-SEA-GX850"));current.put("CASE",id("CASE-NZX-H5F"));current.put("GPU",id("GPU-ASU-4060D"));
        var results=smart.upgrade(current,new BigDecimal("50000000"),"GAMING");assertFalse(results.isEmpty());
        assertTrue(results.stream().allMatch(r->r.after()>r.before()&&r.part().price().compareTo(new BigDecimal("50000000"))<=0));
        assertTrue(smart.upgrade(current,BigDecimal.ONE,"GAMING").isEmpty());
        current.put("CPU",id("CPU-AMD-7600"));assertThrows(IllegalArgumentException.class,()->smart.upgrade(current,new BigDecimal("50000000"),"WORK"));
    }
    @Test void concurrentFlashClaimCannotExceedQuota() throws Exception {
        var p=product("CPU-INT-13400F");int campaign=campaign("FLASH",p,1,1);
        var gate=new java.util.concurrent.CountDownLatch(1);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(()->{gate.await();try{promos.join(campaign,a);return true;}catch(IllegalArgumentException e){return false;}});
            var second=pool.submit(()->{gate.await();try{promos.join(campaign,b);return true;}catch(IllegalArgumentException e){return false;}});
            gate.countDown();int successes=(first.get(10,java.util.concurrent.TimeUnit.SECONDS)?1:0)+(second.get(10,java.util.concurrent.TimeUnit.SECONDS)?1:0);
            assertEquals(1,successes);assertEquals(1,db.queryForObject("select count(*) from competitive_claims where campaign_id=?",Integer.class,campaign));
        } finally {pool.shutdownNow();}
    }
    @Test void failedPriceAlertCanRetryWithoutDuplicateAfterSuccess(){
        Product p=product("SSD-SAM-980P1T");BigDecimal original=p.getPrice(),target=original.subtract(new BigDecimal("5000")).setScale(0);
        alerts.watch(b,p.getId(),target);long id=db.queryForObject("select id from price_alerts where user_id=? and product_id=?",Long.class,b,p.getId());
        when(mail.available()).thenReturn(true);
        doThrow(new IllegalStateException("SMTP offline")).doNothing().when(mail).send(eq("khach2@pcgear.vn"),anyString(),anyString());
        try {
            db.update("update products set price=? where id=?",target,p.getId());
            alerts.sendPending();assertEquals("WATCHING",db.queryForObject("select state from price_alerts where id=?",String.class,id));
            db.update("update price_alerts set next_attempt_at=? where id=?",java.sql.Timestamp.valueOf(LocalDateTime.now().minusMinutes(1)),id);
            alerts.sendPending();alerts.sendPending();assertEquals("SENT",db.queryForObject("select state from price_alerts where id=?",String.class,id));
            verify(mail,times(2)).send(eq("khach2@pcgear.vn"),anyString(),anyString());
        }finally{db.update("update products set price=? where id=?",original,p.getId());}
    }
    @Test void upgradeDropdownsRenderCatalogAndPreserveSelections() throws Exception {
        var mvc=MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build();
        var required=Map.of("cpu","CPU-INT-13400F","mb","MB-ASU-B760MD4","ram","RAM-KIN-16D4",
                "psu","PSU-SEA-GX850","pcCase","CASE-NZX-H5F","gpu","GPU-ASU-4060D","cooler","CLR-TR-PA120SE");
        var submission=get("/competitive/upgrade");
        required.forEach((param,sku)->submission.param(param,Integer.toString(id(sku))));
        for (boolean submitted : List.of(false,true)) {
            String html=mvc.perform(submitted?submission:get("/competitive/upgrade"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            for (var entry : required.entrySet()) {
                String param=entry.getKey();
                var select=java.util.regex.Pattern.compile("(?s)<select\\b(?=[^>]*\\bname=\""+param+"\")[^>]*>(.*?)</select>").matcher(html);
                assertTrue(select.find(),"Missing Smart Upgrade dropdown: "+param);
                var option=java.util.regex.Pattern.compile("<option\\b(?=[^>]*\\bvalue=\""+id(entry.getValue())+"\")[^>]*>").matcher(select.group(1));
                assertTrue(option.find(),"Missing catalogue item for "+param);
                if(submitted)assertTrue(option.group().contains("selected"),"Selection was lost: "+param);
            }
        }
    }
    @Test void mvcPagesSecurityAndCsrf() throws Exception{
        var mvc=MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build();
        var customer=new CustomUserDetails(users.findById(a).orElseThrow());
        var admin=new CustomUserDetails(users.findByEmail("admin@pcgear.vn").orElseThrow());
        mvc.perform(get("/competitive")).andExpect(status().isOk()).andExpect(view().name("client/competitive"));
        mvc.perform(get("/competitive/combo").param("budget","30000000")).andExpect(status().isOk());
        mvc.perform(get("/competitive/upgrade")).andExpect(status().isOk());
        mvc.perform(get("/admin/competitive").with(user(customer))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/competitive").with(user(admin))).andExpect(status().isOk());
        mvc.perform(post("/competitive/alert").with(user(customer)).param("productId","1").param("target","1")).andExpect(status().isForbidden());
    }
}
