package com.group4.ecommerceplatform;

import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.group4.ecommerceplatform.bank.*;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"bank.code=999999","bank.account-number=0000000000","bank.account-name=QA TEST ONLY","bank.name=BANK QA"})
@Transactional
class BankPaymentTests {
    @org.springframework.test.context.DynamicPropertySource
    static void isolated(org.springframework.test.context.DynamicPropertyRegistry props) {
        if ("h2".equals(System.getProperty("spring.profiles.active")))
            props.add("spring.datasource.url",()->"jdbc:h2:mem:bank_qa;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    }

    @Autowired WebApplicationContext context;
    @Autowired jakarta.persistence.EntityManager em;
    @Autowired OrderRepository orders;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired CouponRepository coupons;
    @Autowired TransactionHistoryRepository ledger;
    @Autowired com.group4.ecommerceplatform.services.client.OrderService service;
    @Autowired com.group4.ecommerceplatform.services.client.CheckoutQuotes quotes;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("clientCartService") com.group4.ecommerceplatform.services.client.CartService cart;
    @Autowired com.group4.ecommerceplatform.services.client.CouponClientService couponService;
    MockMvc mvc;
    CustomUserDetails buyer, other, admin;
    Product gpu;
    Coupon coupon;

    @BeforeEach void setup() {
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        buyer=details("khach1@pcgear.vn");
        other=details("khach2@pcgear.vn");
        admin=details("admin@pcgear.vn");
        gpu=products.findBySku("GPU-MSI-4070SV").orElseThrow();
        coupon=coupons.findByCodeIgnoreCase("PCGEAR10").orElseThrow();
    }

    CustomUserDetails details(String email) {
        return new CustomUserDetails(users.findByEmail(email).orElseThrow());
    }

    Order create() {
        var item=new CartProduct();
        item.setProductId(gpu.getId());
        item.setQuantity(1);
        return service.createOrderFromCart(users.findById(buyer.getId()).orElseThrow(),
                UUID.randomUUID().toString(),List.of(item),gpu.getPrice(),"BANK_TRANSFER",
                "Test shipping address","0900000000",null,"PCGEAR10");
    }

    String url(Order o) { return "/payment/bank-transfer/"+o.getId(); }
    String review(Order o) { return "/admin/orders/"+o.getId()+"/bank"; }
    void report(Order o) throws Exception {
        mvc.perform(post(url(o)+"/report").with(user(buyer)).with(csrf()).param("paymentStatus","PAID"))
                .andExpect(redirectedUrl(url(o)));
        assertEquals("PENDING_VERIFICATION",o.getPaymentStatus());
        assertNull(o.getPaidAt());
    }
    void decide(Order o,String action,String ref) throws Exception {
        mvc.perform(post(review(o)).with(user(admin)).with(csrf()).param("action",action)
                .param("reference",ref).param("note","QA").param("amount","1"))
                .andExpect(redirectedUrl("/admin/orders/detail/"+o.getId()));
    }
    void cancel(Order o) throws Exception {
        mvc.perform(post("/orders/"+o.getId()+"/cancel").with(user(buyer)).with(csrf()))
                .andExpect(redirectedUrl("/orders"));
    }

    @Test void codCannotUseTransferPageOrReportEvenWithBankConfigured() throws Exception {
        var item = new CartProduct();
        item.setProductId(gpu.getId());
        item.setQuantity(1);
        Order order = service.createOrderFromCart(users.findById(buyer.getId()).orElseThrow(),
                UUID.randomUUID().toString(), List.of(item), gpu.getPrice(), "COD",
                "Test shipping address", "0900000000", null);
        em.flush();
        assertEquals("UNPAID", order.getPaymentStatus());
        mvc.perform(get(url(order)).with(user(buyer))).andExpect(status().isForbidden());
        mvc.perform(get(url(order)+"/qr").with(user(buyer))).andExpect(status().isForbidden());
        mvc.perform(post(url(order)+"/report").with(user(buyer)).with(csrf())).andExpect(status().isForbidden());
        assertEquals("UNPAID", orders.findById(order.getId()).orElseThrow().getPaymentStatus());
    }

    @Test void checkoutAndDecodeActualPng() throws Exception {
        mvc.perform(post("/cart/add").with(user(buyer)).with(csrf()).param("productId",gpu.getId().toString()))
                .andExpect(status().is3xxRedirection());
        // Mimic separate HTTP requests despite the shared rollback transaction.
        em.flush();
        em.clear();
        String nonce=UUID.randomUUID().toString();
        var total=cart.calculateCartTotal(buyer.getId());
        var discount=couponService.previewCoupon("PCGEAR10",total).getDiscountAmount();
        String quote=quotes.issue(buyer.getId(),nonce,cart.getCartItems(buyer.getId()),"PCGEAR10",discount);
        var result=mvc.perform(post("/cart/checkout/proceed").with(user(buyer)).with(csrf())
                .param("address","Test shipping address").param("phone","0900000000")
                .param("paymentMethod","BANK_TRANSFER").param("couponCode","PCGEAR10")
                .param("checkoutToken",nonce).param("quoteToken",quote).param("expectedSubtotal",total.toPlainString())
                .param("finalPrice","1").param("paymentStatus","PAID").param("bankAccount","111"))
                .andExpect(flash().attributeCount(0))
                .andExpect(redirectedUrlPattern("/payment/bank-transfer/*")).andReturn();
        String path=result.getResponse().getRedirectedUrl();
        Order order=orders.findById(Integer.parseInt(path.substring(path.lastIndexOf('/')+1))).orElseThrow();
        assertEquals("UNPAID",order.getPaymentStatus());
        assertEquals(total.subtract(discount).add(quotes.fee()).setScale(0,java.math.RoundingMode.HALF_UP),order.getFinalPrice().setScale(0));
        mvc.perform(get(path).with(user(buyer))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("QA TEST ONLY")));
        var bytes=mvc.perform(get(path+"/qr").with(user(buyer))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        var png=ImageIO.read(new ByteArrayInputStream(bytes));
        var source=new RGBLuminanceSource(512,512,png.getRGB(0,0,512,512,null,0,512));
        String decoded=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
        String memo="PCGEAR"+order.getId();
        String amount=order.getFinalPrice().toBigIntegerExact().toString();
        String expected="00020101021238540010A00000072701240006999999011000000000000208QRIBFTTA530370454"+String.format("%02d",amount.length())+amount+"5802VN62"
                +"%02d08%02d".formatted(memo.length()+4,memo.length())+memo+"6304";
        assertEquals(expected,decoded.substring(0,decoded.length()-4));
        int crc=65535;
        for(char ch:expected.toCharArray()) for(int i=7;i>=0;i--){
            int bit=((crc>>>15)^(ch>>>i))&1;
            crc=(crc<<1)&65535;
            if(bit==1)crc^=4129;
        }
        assertEquals("%04X".formatted(crc),decoded.substring(decoded.length()-4));
    }

    @Test void scopedTransferAndAdminOnly() throws Exception {
        var order=create();
        var staff=new User();
        staff.setEmail(UUID.randomUUID()+"@example.org");
        staff.setFullName("QA Staff");
        staff.setPassword(buyer.getPassword());
        staff.setRole("STAFF");
        var agent=new CustomUserDetails(users.saveAndFlush(staff));
        for (var principal:List.of(other,agent,admin)) {
            mvc.perform(get(url(order)).with(user(principal))).andExpect(status().isForbidden());
            mvc.perform(get(url(order)+"/qr").with(user(principal))).andExpect(status().isForbidden());
            mvc.perform(post(url(order)+"/report").with(user(principal)).with(csrf())).andExpect(status().isForbidden());
        }
        mvc.perform(post(url(order)+"/report").with(user(buyer))).andExpect(status().isForbidden());
        report(order);
        for (var principal:List.of(buyer,other,agent))
            mvc.perform(post(review(order)).with(user(principal)).with(csrf()).param("action","CONFIRM"))
                    .andExpect(status().isForbidden());
        mvc.perform(post(review(order)).with(user(admin))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/orders/to-next-handle-status/"+order.getId()).with(user(admin)).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertEquals("PENDING",order.getShippingStatus());
        assertEquals("PENDING_VERIFICATION",order.getPaymentStatus());
    }

    @Test void paidOnceAndRefundedOnlyAfterConfirmation() throws Exception {
        int stock=gpu.getStockQuantity(), used=coupon.getUsedCount();
        Order o=create();
        report(o);
        report(o);
        decide(o,"CONFIRM","");
        assertEquals("PENDING_VERIFICATION",o.getPaymentStatus());
        decide(o,"CONFIRM","QA-PAY-A");
        decide(o,"CONFIRM","QA-PAY-B");
        assertEquals("PAID",o.getPaymentStatus());
        assertNotNull(o.getPaidAt());
        assertEquals(stock-1,gpu.getStockQuantity());
        assertEquals(used+1,coupon.getUsedCount());
        var rows=ledger.findByOrderIdOrderByCreatedAtDesc(o.getId());
        assertEquals(2,rows.size());
        assertTrue(rows.stream().anyMatch(tx -> tx.getActor().getId().equals(admin.getId())
                && tx.getAmount().compareTo(o.getFinalPrice())==0 && "SUCCESS".equals(tx.getStatus())));
        cancel(o);
        assertEquals("REFUND_PENDING",o.getPaymentStatus());
        assertEquals(stock,gpu.getStockQuantity());
        assertEquals(used,coupon.getUsedCount());
        decide(o,"REFUND","QA-REFUND-A");
        decide(o,"REFUND","QA-REFUND-B");
        assertEquals("REFUNDED",o.getPaymentStatus());
        assertEquals(4,ledger.findByOrderIdOrderByCreatedAtDesc(o.getId()).size());
    }

    @Test void uniqueMemoAndReferenceAndRecheck() throws Exception {
        Order a=create(), b=create();
        assertNotEquals(a.getTransferMemo(),b.getTransferMemo());
        report(a);
        decide(a,"REJECT","");
        assertEquals("FAILED",a.getPaymentStatus());
        report(a);
        decide(a,"RECHECK","");
        assertEquals("UNPAID",a.getPaymentStatus());
        report(a);
        decide(a,"CONFIRM","REF-ABC");
        report(b);
        decide(b,"CONFIRM"," ref-abc ");
        assertEquals("PENDING_VERIFICATION",b.getPaymentStatus());
        mvc.perform(get("/admin/orders").with(user(admin)).param("keyword",b.getTransferMemo()))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(b.getOrderCode())));
        mvc.perform(get("/admin/orders").with(user(admin)).param("method","BANK_TRANSFER").param("state","PENDING_VERIFICATION"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(b.getTransferMemo())));
    }

    @Test void unpaidCancellationRestoresStockAndCouponOnce() throws Exception {
        int stock=gpu.getStockQuantity(), used=coupon.getUsedCount();
        var o=create();
        cancel(o);
        cancel(o);
        assertEquals("CANCELLED",o.getPaymentStatus());
        assertEquals(stock,gpu.getStockQuantity());
        assertEquals(used,coupon.getUsedCount());
        assertEquals(1,ledger.findByOrderIdOrderByCreatedAtDesc(o.getId()).size());
    }

    @Test
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentReviewPostsOnlyOneCredit() throws Exception {
        try (var conn=context.getBean(javax.sql.DataSource.class).getConnection()) {
            Assumptions.assumeTrue(conn.getMetaData().getURL().startsWith("jdbc:h2:mem:")
                    || conn.getCatalog().matches("PCGearBankQA[0-9]+"));
        }
        var order=create();
        mvc.perform(post(url(order)+"/report").with(user(buyer)).with(csrf())).andExpect(status().is3xxRedirection());
        var barrier=new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.Callable<Boolean> attempt=()->{
            barrier.await(5,java.util.concurrent.TimeUnit.SECONDS);
            return mvc.perform(post(review(order)).with(user(admin)).with(csrf()).param("action","CONFIRM")
                    .param("reference",UUID.randomUUID().toString())).andReturn().getFlashMap().containsKey("successMessage");
        };
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var first=pool.submit(attempt);
            var second=pool.submit(attempt);
            assertNotEquals(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS));
        }
        assertEquals(1,ledger.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(row->"SUCCESS".equals(row.getStatus())).count());
        cancel(order);
        decide(order,"REFUND",UUID.randomUUID().toString());
        assertEquals("REFUNDED",orders.findById(order.getId()).orElseThrow().getPaymentStatus());
    }

    @Test void incompleteConfigDisablesQr() {
        var invalid=new BankConfig("999999","","QA","QA");
        assertFalse(invalid.available());
        assertThrows(IllegalArgumentException.class,()->VietQr.payload(invalid,BigDecimal.ONE,"PCGEAR1"));
    }
}
