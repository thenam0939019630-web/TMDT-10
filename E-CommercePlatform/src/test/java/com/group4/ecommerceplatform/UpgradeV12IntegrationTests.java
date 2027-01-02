package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.client.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:PCGearV12;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1","checkout.shipping-fee=30000"})
@ActiveProfiles("h2")
class UpgradeV12IntegrationTests {
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired @Qualifier("clientCartService") CartService cart;
    @Autowired CheckoutCoordinator checkout;
    @Autowired CheckoutQuotes quotes;
    @Autowired OrderService service;
    @Autowired AddressBook addresses;
    @Autowired @Qualifier("clientProductService") ProductService catalog;
    @Autowired JdbcTemplate jdbc;
    @Test void signedQuoteReplayAndCustomerCancellationKeepOrderSkuFeeAndStock(){
        var user=users.findByEmail("khach1@pcgear.vn").orElseThrow();
        var product=products.findBySku("GPU-ASU-4060D").orElseThrow();
        int before=product.getStockQuantity();int uid=user.getId();
        cart.clearCart(uid);cart.addProductToCart(uid,product.getId(),1);
        String nonce=UUID.randomUUID().toString();
        var subtotal=cart.calculateCartTotal(uid);
        String q=quotes.issue(uid,nonce,cart.getCartItems(uid),null,BigDecimal.ZERO);
        var result=checkout.placeQuoted(uid,nonce,"COD","123 Test Street HCM","0901234567",null,null,subtotal,q);
        assertFalse(result.replay());
        assertEquals("UNPAID",result.order().getPaymentStatus());
        assertEquals(0,new BigDecimal("30000").compareTo(result.order().getShippingFee()));
        assertEquals(0,subtotal.add(new BigDecimal("30000")).compareTo(result.order().getFinalPrice()));
        assertEquals(product.getSku(),result.order().getOrderDetails().getFirst().getProductSkuSnapshot());
        assertTrue(checkout.placeQuoted(uid,nonce,"COD","123 Test Street HCM","0901234567",null,null,subtotal,q).replay());
        assertThrows(IllegalArgumentException.class,()->checkout.placeQuoted(uid,nonce,"COD","Different address HCM","0901234567",null,null,subtotal,q));
        assertEquals(before-1,jdbc.queryForObject("select stock_quantity from products where id=?",Integer.class,product.getId()));
        service.customerCancel(result.order().getId(),uid,"Test reason");
        assertEquals(before,jdbc.queryForObject("select stock_quantity from products where id=?",Integer.class,product.getId()));
        assertEquals(2,jdbc.queryForObject("select count(*) from inventory_transactions where order_id=?",Integer.class,result.order().getId()));
    }
    @Test void invalidQuoteRollsBackOrderInventoryAndCart(){
        var user=users.findByEmail("khach2@pcgear.vn").orElseThrow();
        var product=products.findBySku("GPU-ASU-4060D").orElseThrow();
        int uid=user.getId(),before=product.getStockQuantity();
        cart.clearCart(uid);cart.addProductToCart(uid,product.getId(),1);
        long count=orders.count();String nonce=UUID.randomUUID().toString();
        BigDecimal total=cart.calculateCartTotal(uid);
        assertThrows(IllegalArgumentException.class,()->checkout.placeQuoted(uid,nonce,"COD","123 Test Street HCM","0901234567",null,null,total,"tampered"));
        assertEquals(count,orders.count());assertEquals(1,cart.getCartItems(uid).size());
        assertEquals(before,jdbc.queryForObject("select stock_quantity from products where id=?",Integer.class,product.getId()));
        cart.clearCart(uid);
    }
    @Test void defaultAddressIsOwnedAndSpecFilterMatchesExactValue(){
        int owner=users.findByEmail("khach1@pcgear.vn").orElseThrow().getId();
        int other=users.findByEmail("khach2@pcgear.vn").orElseThrow().getId();
        addresses.save(owner,null,"Home","0901234567","123 Test Street HCM");
        int id=addresses.list(owner).getFirst().id();
        addresses.setDefault(owner,id);
        assertTrue(addresses.list(owner).getFirst().isDefault());
        assertThrows(IllegalArgumentException.class,()->addresses.setDefault(other,id));
        addresses.delete(owner,id);
        var cpu=products.findBySku("CPU-AMD-7800X3D").orElseThrow();
        // Query through persisted category ID rather than lazy relation outside tx.
        Integer category=jdbc.queryForObject("select category_id from products where id=?",Integer.class,cpu.getId());
        var matches=catalog.filterProducts(category,null,null,null,null,"price_asc",PageRequest.of(0,30),"socket","AM5");
        assertTrue(matches.getContent().stream().anyMatch(x->x.getId().equals(cpu.getId())));
        assertThrows(IllegalArgumentException.class,()->catalog.filterProducts(category,null,BigDecimal.TEN,BigDecimal.ONE,null,"updated",PageRequest.of(0,10)));
    }
}
