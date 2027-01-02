package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.auth.impl.AuthServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.CartServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.OrderServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class Phase2RegressionTests {
    private final UserRepository users = mock(UserRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderDetailRepository details = mock(OrderDetailRepository.class);

    private User user() {
        User u = new User();
        u.setId(1);
        u.setFullName("Test User");
        u.setEmail("test@example.invalid");
        return u;
    }

    private Product product() {
        Product p = new Product();
        p.setId(2);
        p.setName("Original CPU name");
        p.setPrice(new BigDecimal("100.25"));
        p.setStockQuantity(10);
        return p;
    }

    private CartProduct item(Product p, int quantity) {
        CartProduct item = new CartProduct();
        item.setProductId(p.getId());
        item.setProduct(p);
        item.setQuantity(quantity);
        return item;
    }

    private OrderServiceImpl orderService() {
        OrderServiceImpl service = new OrderServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", users);
        ReflectionTestUtils.setField(service, "productRepository", products);
        ReflectionTestUtils.setField(service, "orderRepository", orders);
        ReflectionTestUtils.setField(service, "orderDetailRepository", details);
        return service;
    }

    @Test
    void addingToExistingCartCannotWrapQuantityBelowZero() {
        CartServiceImpl service = new CartServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", users);
        when(users.findByIdForUpdate(1)).thenReturn(Optional.of(new User()));
        CartRepository carts = mock(CartRepository.class);
        CartProductRepository items = mock(CartProductRepository.class);
        ReflectionTestUtils.setField(service, "cartRepository", carts);
        ReflectionTestUtils.setField(service, "cartProductRepository", items);
        ReflectionTestUtils.setField(service, "productRepository", products);
        Cart c = new Cart();
        c.setId(3);
        Product p = product();
        p.setIsActive(true);
        CartProduct existing = item(p, 1);
        when(products.findById(2)).thenReturn(Optional.of(p));
        when(carts.findByUserId(1)).thenReturn(Optional.of(c));
        when(items.findByCartIdAndProductId(3, 2)).thenReturn(Optional.of(existing));
        assertThrows(IllegalArgumentException.class, () -> service.addProductToCart(1, 2, Integer.MAX_VALUE));
        assertEquals(1, existing.getQuantity());
    }

    @Test
    void cartKeepsDecimalCents() {
        CartServiceImpl service = new CartServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", users);
        when(users.findByIdForUpdate(1)).thenReturn(Optional.of(new User()));
        CartRepository carts = mock(CartRepository.class);
        CartProductRepository items = mock(CartProductRepository.class);
        ReflectionTestUtils.setField(service, "cartRepository", carts);
        ReflectionTestUtils.setField(service, "cartProductRepository", items);
        Cart c = new Cart();
        c.setId(3);
        when(carts.findByUserId(1)).thenReturn(Optional.of(c));
        when(items.findByCartId(3)).thenReturn(List.of(item(product(), 3)));
        assertEquals(new BigDecimal("300.75"), service.calculateCartTotal(1));
    }

    @Test
    void codOrderStartsUnpaidAndStoresSnapshotAndReceiverFields() {
        Product p = product();
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(p));
        when(orders.save(any(Order.class))).thenAnswer(call -> {
            Order order = call.getArgument(0);
            order.setId(4);
            return order;
        });
        Order order = orderService().createOrderFromCart(user(), "TEST-ORDER", List.of(item(p, 2)),
                new BigDecimal("200.50"), "COD", "Test delivery address", "0900000000", "Test note");
        assertEquals("UNPAID", order.getPaymentStatus());
        assertNull(order.getPaidAt());
        assertEquals(new BigDecimal("200.50"), order.getSubtotalPrice());
        assertEquals("0900000000", order.getReceiverPhone());
        assertEquals("Test note", order.getNote());
        assertEquals("Original CPU name", order.getOrderDetails().getFirst().getProductNameSnapshot());
        assertEquals(8, p.getStockQuantity());
    }

    @Test
    void rejectsUnsupportedPaymentMethodBeforeSaving() {
        assertThrows(IllegalArgumentException.class, () -> orderService().createOrderFromCart(user(), "TEST",
                List.of(item(product(), 1)), new BigDecimal("100.25"), "CARD", "Test address"));
        verifyNoInteractions(orders, products);
    }

    @Test
    void rejectsNonPositiveQuantityAndStaleTotal() {
        when(orders.save(any(Order.class))).thenAnswer(call -> call.getArgument(0));
        assertThrows(IllegalArgumentException.class, () -> orderService().createOrderFromCart(user(), "TEST",
                List.of(item(product(), 0)), BigDecimal.ZERO, "COD", "Test address"));
        Product p = product();
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(p));
        assertThrows(IllegalArgumentException.class, () -> orderService().createOrderFromCart(user(), "TEST",
                List.of(item(p, 1)), new BigDecimal("1.00"), "COD", "Test address"));
        verifyNoInteractions(details);
    }

    @Test
    void cancellationRestoresStockOnceAndStopsShipping() {
        Product p = product();
        Order o = new Order();
        o.setId(4);
        o.setPaymentMethod("COD");
        o.setPaymentStatus("UNPAID");
        OrderDetail d = new OrderDetail();
        d.setProductId(2);
        d.setQuantity(2);
        o.setOrderDetails(List.of(d));
        when(orders.findByIdForUpdate(4)).thenReturn(Optional.of(o));
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(p));
        OrderServiceImpl service = orderService();
        service.cancelOrder(4);
        assertEquals(12, p.getStockQuantity());
        assertEquals("CANCELLED", o.getShippingStatus());
        assertThrows(RuntimeException.class, () -> service.cancelOrder(4));
        assertEquals(12, p.getStockQuantity());
    }

    @Test
    void bcryptLoginRejectsPlaintextAndRegistrationCannotAssignAdmin() {
        AuthServiceImpl service = new AuthServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", users);
        User u = user();
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        u.setPassword(encoder.encode("TestPassword123"));
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        assertSame(u, service.login(u.getEmail(), "TestPassword123"));
        assertThrows(RuntimeException.class, () -> service.login(u.getEmail(), "IncorrectPassword"));
        u.setPassword("TestPassword123");
        assertThrows(RuntimeException.class, () -> service.login(u.getEmail(), "TestPassword123"));
        User newcomer = user();
        newcomer.setId(null);
        newcomer.setEmail("new@example.invalid");
        newcomer.setPassword("TestPassword123");
        newcomer.setRole("ADMIN");
        when(users.findByEmail(newcomer.getEmail())).thenReturn(Optional.empty());
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        User saved = service.register(newcomer);
        assertEquals("USER", saved.getRole());
        assertTrue(encoder.matches("TestPassword123", saved.getPassword()));
    }

    @Test
    void rejectsPasswordsOverBcryptByteLimit() {
        AuthServiceImpl service = new AuthServiceImpl();
        User u = user();
        u.setPassword("a" + "ệ".repeat(24));
        assertThrows(IllegalArgumentException.class, () -> service.register(u));
    }

    @Test
    void adminCannotSilentlyAssignAnArbitraryBrand() {
        var service = new com.group4.ecommerceplatform.services.admin.impl.ProductServiceImpl();
        Product p = product();
        Category category = new Category();
        category.setId(1);
        p.setCategory(category);
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
    }

}
