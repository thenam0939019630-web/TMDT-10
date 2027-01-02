package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"bank.code=","bank.account-number=","bank.account-name=","bank.name="})
class BankDisabledTests {
    @org.springframework.test.context.DynamicPropertySource
    static void isolated(org.springframework.test.context.DynamicPropertyRegistry props) {
        if ("h2".equals(System.getProperty("spring.profiles.active")))
            props.add("spring.datasource.url",()->"jdbc:h2:mem:disabled_qa;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    }

    @Test @Transactional
    void disabledBankKeepsCodAndCart(@Autowired WebApplicationContext context, @Autowired UserRepository users,
            @Autowired ProductRepository products, @Autowired OrderRepository orders,
            @Autowired jakarta.persistence.EntityManager em, @Autowired com.group4.ecommerceplatform.services.client.CheckoutQuotes quotes, @Autowired @org.springframework.beans.factory.annotation.Qualifier("clientCartService") com.group4.ecommerceplatform.services.client.CartService cart) throws Exception {
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var buyer=new CustomUserDetails(users.findByEmail("khach1@pcgear.vn").orElseThrow());
        var product=products.findBySku("CPU-AMD-7600").orElseThrow();
        long count=orders.count();
        mvc.perform(post("/cart/add").with(user(buyer)).with(csrf()).param("productId",product.getId().toString()))
                .andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();
        mvc.perform(get("/cart/checkout").with(user(buyer))).andExpect(status().isOk())
                .andExpect(model().attribute("bankAvailable",false));
        String nonce=java.util.UUID.randomUUID().toString();
        var total=cart.calculateCartTotal(buyer.getId());
        String quote=quotes.issue(buyer.getId(),nonce,cart.getCartItems(buyer.getId()),null,java.math.BigDecimal.ZERO);
        for(String method : new String[]{"MOMO","MOMO_PERSONAL","SIMULATED","BANK_TRANSFER"}) {
            mvc.perform(post("/cart/checkout/proceed").with(user(buyer)).with(csrf())
                    .param("paymentMethod",method).param("address","Test shipping address").param("phone","0900000000").param("checkoutToken",nonce).param("quoteToken",quote).param("expectedSubtotal",total.toPlainString()))
                    .andExpect(redirectedUrl("/cart/checkout"));
            assertEquals(count,orders.count());
        }
        mvc.perform(post("/cart/checkout/proceed").with(user(buyer)).with(csrf())
                .param("paymentMethod","COD").param("address","Test shipping address").param("phone","0900000000").param("checkoutToken",nonce).param("quoteToken",quote).param("expectedSubtotal",total.toPlainString()))
                .andExpect(redirectedUrlPattern("/orders?success=true&orderCode=*"));
        assertEquals(count+1,orders.count());
    }
}
