package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.config.MomoConfig;
import com.group4.ecommerceplatform.controllers.client.MomoPaymentController;
import com.group4.ecommerceplatform.dto.MomoIPNRequest;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.auth.impl.AuthServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.CartServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.OrderServiceImpl;
import com.group4.ecommerceplatform.services.payment.impl.MomoPaymentServiceImpl;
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
    void momoOrderStartsPendingAndStoresSnapshotAndReceiverFields() {
        Product p = product();
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(p));
        when(orders.save(any(Order.class))).thenAnswer(call -> {
            Order order = call.getArgument(0);
            order.setId(4);
            return order;
        });
        Order order = orderService().createOrderFromCart(user(), "TEST-ORDER", List.of(item(p, 2)),
                new BigDecimal("200.50"), "MOMO", "Test delivery address", "0900000000", "Test note");
        assertEquals("PENDING", order.getPaymentStatus());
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

    private MomoConfig config() {
        MomoConfig c = new MomoConfig();
        c.setPartnerCode("TEST_PARTNER");
        c.setAccessKey("test-access-value");
        c.setSecretKey("test-secret-value");
        c.setEndpoint("https://example.invalid");
        return c;
    }

    private MomoPaymentServiceImpl paymentService(MomoConfig c, TransactionHistoryRepository histories) {
        MomoPaymentServiceImpl service = new MomoPaymentServiceImpl();
        ReflectionTestUtils.setField(service, "momoConfig", c);
        ReflectionTestUtils.setField(service, "orderRepository", orders);
        ReflectionTestUtils.setField(service, "transactionHistoryRepository", histories);
        ReflectionTestUtils.setField(service, "productRepository", products);
        return service;
    }

    private MomoIPNRequest callback(MomoConfig c) throws Exception {
        return callback(c, 0);
    }

    private MomoIPNRequest callback(MomoConfig c, int resultCode) throws Exception {
        MomoIPNRequest dto = new MomoIPNRequest(c.getPartnerCode(), "TEST", "REQUEST", 200L,
                "Test order", "momo_wallet", 123L, resultCode, "Successful", "qr", 1000L, "", null);
        String raw = "accessKey=" + c.getAccessKey()
                + "&amount=200&extraData=&message=Successful&orderId=TEST&orderInfo=Test order"
                + "&orderType=momo_wallet&partnerCode=" + c.getPartnerCode()
                 + "&payType=qr&requestId=REQUEST&responseTime=1000&resultCode=" + resultCode + "&transId=123";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(c.getSecretKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        dto.setSignature(HexFormat.of().formatHex(mac.doFinal(raw.getBytes(StandardCharsets.UTF_8))));
        return dto;
    }

    @Test
    void missingOptionalMomoConfigurationDoesNotNeedRepositoryAccess() {
        MomoPaymentServiceImpl service = paymentService(new MomoConfig(), mock(TransactionHistoryRepository.class));
        assertThrows(IllegalStateException.class, () -> service.createPaymentUrl(new Order()));
        assertFalse(service.handleIPNCallback(new MomoIPNRequest()));
        verifyNoInteractions(orders);
    }

    @Test
    void verifiedMomoCallbackPaysAndRecordsHistoryOnlyOnce() throws Exception {
        MomoConfig c = config();
        TransactionHistoryRepository histories = mock(TransactionHistoryRepository.class);
        MomoPaymentServiceImpl service = paymentService(c, histories);
        Order o = new Order();
        o.setId(4);
        o.setPaymentMethod("MOMO");
        o.setFinalPrice(new BigDecimal("200.00"));
        when(orders.findByOrderCodeForUpdate("TEST")).thenReturn(Optional.of(o));
        when(histories.findByOrderIdAndTransactionCode(4, "123")).thenReturn(Optional.empty());
        MomoIPNRequest dto = callback(c);
        assertTrue(service.handleIPNCallback(dto));
        assertEquals("PAID", o.getPaymentStatus());
        assertNotNull(o.getPaidAt());
        var capture = org.mockito.ArgumentCaptor.forClass(TransactionHistory.class);
        verify(histories).save(capture.capture());
        assertEquals("SUCCESS", capture.getValue().getStatus());
        when(histories.findByOrderIdAndTransactionCode(4, "123")).thenReturn(Optional.of(capture.getValue()));
        assertTrue(service.handleIPNCallback(dto));
        verify(orders, times(1)).save(o);
        dto.setSignature("invalid-signature");
        assertFalse(service.handleIPNCallback(dto));
    }

    @Test
    void rejectsCallbackWithValidSignatureButWrongAmountOrPartner() throws Exception {
        MomoConfig c = config();
        TransactionHistoryRepository histories = mock(TransactionHistoryRepository.class);
        MomoPaymentServiceImpl service = paymentService(c, histories);
        Order o = new Order();
        o.setPaymentMethod("MOMO");
        o.setFinalPrice(new BigDecimal("300"));
        when(orders.findByOrderCodeForUpdate("TEST")).thenReturn(Optional.of(o));
        MomoIPNRequest dto = callback(c);
        assertFalse(service.handleIPNCallback(dto));
        dto.setPartnerCode("OTHER");
        assertFalse(service.handleIPNCallback(dto));
        verify(orders, never()).save(any());
        verifyNoInteractions(histories);
    }

    @Test
    void failedGatewayCallbackReleasesReservedStockOnce() throws Exception {
        MomoConfig c = config();
        TransactionHistoryRepository histories = mock(TransactionHistoryRepository.class);
        MomoPaymentServiceImpl service = paymentService(c, histories);
        Order o = new Order();
        o.setId(4);
        o.setPaymentMethod("MOMO");
        o.setFinalPrice(new BigDecimal("200.00"));
        OrderDetail d = new OrderDetail();
        d.setProductId(2);
        d.setQuantity(2);
        o.setOrderDetails(List.of(d));
        Product p = product();
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(p));
        when(orders.findByOrderCodeForUpdate("TEST")).thenReturn(Optional.of(o));
        when(histories.findByOrderIdAndTransactionCode(4, "123")).thenReturn(Optional.empty());
        assertTrue(service.handleIPNCallback(callback(c, 1006)));
        assertEquals("FAILED", o.getPaymentStatus());
        assertEquals("CANCELLED", o.getShippingStatus());
        assertEquals(12, p.getStockQuantity());
        assertNull(o.getPaidAt());
        assertFalse(service.handleIPNCallback(callback(c, 1006)));
        assertEquals(12, p.getStockQuantity());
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

    @Test
    void browserReturnCannotCreateOrPayAnOrder() {
        MomoPaymentController controller = new MomoPaymentController();
        com.group4.ecommerceplatform.services.client.OrderService service =
                mock(com.group4.ecommerceplatform.services.client.OrderService.class);
        ReflectionTestUtils.setField(controller, "orderService", service);
        var helper = mock(com.group4.ecommerceplatform.security.CurrentUserHelper.class);
        when(helper.getCurrentUserId()).thenReturn(1);
        ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 1);
        Order o = new Order();
        o.setId(4);
        o.setPaymentMethod("MOMO");
        when(service.findByOrderCode("TEST")).thenReturn(o);
        when(service.getOrderDetail(4, 1)).thenReturn(o);
        assertEquals("redirect:/orders/4",
                controller.handleReturnUrl("TEST", 0, null, session, new ExtendedModelMap()));
        assertEquals("PENDING", o.getPaymentStatus());
        assertEquals("redirect:/orders/4",
                controller.showPaymentSuccess(4, session, new ExtendedModelMap()));
        verify(service, never()).createOrderFromCart(any(), any(), any(), any(), any(), any());
    }
}
