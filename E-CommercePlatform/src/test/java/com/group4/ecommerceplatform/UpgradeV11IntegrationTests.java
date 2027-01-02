package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.client.*;
import com.group4.ecommerceplatform.services.admin.UserService;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:PCGearV11;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class UpgradeV11IntegrationTests {
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired @Qualifier("clientCartService") CartService cart;
    @Autowired CheckoutCoordinator checkout;
    @Autowired OrderService orderService;
    @Autowired AddressBook addresses;
    @Autowired @Qualifier("adminUserService") UserService adminUsers;
    @Autowired JdbcTemplate jdbc;

    @Test @Transactional
    void replayAndCancelPreserveInventoryLedgerAndOrder() {
        var user=users.findByEmail("khach1@pcgear.vn").orElseThrow();
        var product=products.findBySku("GPU-ASU-4060D").orElseThrow();
        int before=product.getStockQuantity();
        assertTrue(before>0);
        cart.clearCart(user.getId());
        cart.addProductToCart(user.getId(),product.getId(),1);
        String token=UUID.randomUUID().toString();
        BigDecimal total=cart.calculateCartTotal(user.getId());
        var placed=checkout.place(user.getId(),token,"COD","123 Test Street, HCM","0901234567",null,null,total);
        assertFalse(placed.replay());
        assertTrue(cart.getCartItems(user.getId()).isEmpty());
        var repeat=checkout.place(user.getId(),token,"COD","123 Test Street, HCM","0901234567",null,null,total);
        assertTrue(repeat.replay()); assertEquals(placed.order().getId(),repeat.order().getId());
        assertEquals(before-1,products.findById(product.getId()).orElseThrow().getStockQuantity());
        orderService.cancelOrderWithReason(placed.order().getId(),"Test cancellation");
        assertEquals(before,products.findById(product.getId()).orElseThrow().getStockQuantity());
        assertEquals(2,jdbc.queryForObject("select count(*) from inventory_transactions where order_id=?",Integer.class,placed.order().getId()));
        assertEquals(2,jdbc.queryForObject("select count(*) from order_status_history where order_id=?",Integer.class,placed.order().getId()));
        orderService.deleteOrder(placed.order().getId());
        assertTrue(orders.findById(placed.order().getId()).orElseThrow().isHiddenByCustomer());
    }
    @Test @Transactional
    void addressOwnershipAndPermanentSessionVersion() {
        var owner=users.findByEmail("khach1@pcgear.vn").orElseThrow();
        var other=users.findByEmail("khach2@pcgear.vn").orElseThrow();
        var admin=users.findByEmail("admin@pcgear.vn").orElseThrow();
        addresses.save(owner.getId(),null,"Home","0901234567","123 Test Street, HCM");
        int id=addresses.list(owner.getId()).getFirst().id();
        assertThrows(IllegalArgumentException.class,()->addresses.delete(other.getId(),id));
        assertEquals(1,addresses.list(owner.getId()).size());
        var principal=new CustomUserDetails(owner);
        adminUsers.toggleUserActive(owner.getId(),admin.getId());
        adminUsers.toggleUserActive(owner.getId(),admin.getId());
        assertTrue(owner.getIsActive());
        assertNotEquals(principal.getSessionVersion(),owner.getSessionVersion());
    }
    @Test
    void concurrentCheckoutForLastProductAllowsOnlyOneOrder() throws Exception {
        // Dedicated H2 database for this class; unique users keep seeded carts untouched.
        var p=products.findBySku("GPU-ASU-4060D").orElseThrow();
        int original=p.getStockQuantity();
        String email1="race-1-"+UUID.randomUUID()+"@example.test";
        String email2="race-2-"+UUID.randomUUID()+"@example.test";
        User a=new User(); a.setEmail(email1); a.setFullName("Race customer 1"); a.setPassword("test-only-hash");
        User b=new User(); b.setEmail(email2); b.setFullName("Race customer 2"); b.setPassword("test-only-hash");
        a=users.save(a); b=users.save(b);
        final int id1=a.getId(),id2=b.getId(),pid=p.getId();
        var barrier=new java.util.concurrent.CyclicBarrier(2);
        try {
            jdbc.update("update products set stock_quantity=1 where id=?",pid);
            cart.addProductToCart(id1,pid,1);
            cart.addProductToCart(id2,pid,1);
            java.util.concurrent.Callable<Boolean> first=()->{
                barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);
                try { checkout.place(id1,UUID.randomUUID().toString(),"COD","123 Test Street, HCM","0901234567",null,null,p.getPrice()); return true; }
                catch(RuntimeException ex){return false;}
            };
            java.util.concurrent.Callable<Boolean> second=()->{
                barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);
                try { checkout.place(id2,UUID.randomUUID().toString(),"COD","123 Test Street, HCM","0901234567",null,null,p.getPrice()); return true; }
                catch(RuntimeException ex){return false;}
            };
            try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
                var x=pool.submit(first);var y=pool.submit(second);
                assertNotEquals(x.get(30,java.util.concurrent.TimeUnit.SECONDS),y.get(30,java.util.concurrent.TimeUnit.SECONDS));
            }
            assertEquals(0,jdbc.queryForObject("select stock_quantity from products where id=?",Integer.class,pid));
            assertEquals(1,jdbc.queryForObject("select count(*) from orders where user_id in (?,?)",Integer.class,id1,id2));
            assertEquals(1,cart.getCartItems(id1).size()+cart.getCartItems(id2).size());
        } finally {
            jdbc.update("delete from inventory_transactions where order_id in (select id from orders where user_id in (?,?))",id1,id2);
            jdbc.update("delete from order_status_history where order_id in (select id from orders where user_id in (?,?))",id1,id2);
            jdbc.update("delete from order_details where order_id in (select id from orders where user_id in (?,?))",id1,id2);
            jdbc.update("delete from orders where user_id in (?,?)",id1,id2);
            jdbc.update("delete from cart_products where cart_id in (select id from carts where user_id in (?,?))",id1,id2);
            jdbc.update("delete from carts where user_id in (?,?)",id1,id2);
            jdbc.update("delete from users where id in (?,?)",id1,id2);
            jdbc.update("update products set stock_quantity=? where id=?",original,pid);
        }
    }
}
