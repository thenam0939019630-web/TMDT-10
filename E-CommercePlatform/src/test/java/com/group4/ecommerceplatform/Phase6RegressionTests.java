package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.controllers.client.ChatAIController;
import com.group4.ecommerceplatform.controllers.client.ClientCartController;
import com.group4.ecommerceplatform.config.MomoConfig;
import com.group4.ecommerceplatform.dto.*;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.client.*;
import com.group4.ecommerceplatform.services.client.impl.*;
import com.group4.ecommerceplatform.services.payment.MomoPaymentService;
import com.group4.ecommerceplatform.services.payment.impl.MomoPaymentServiceImpl;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit and isolated H2 tests; never writes to PCGearDB or Assignment_1. */
class Phase6RegressionTests {
    private Product product(int id, String slot) {
        Category category = new Category();
        category.setCode(slot);
        Product product = new Product();
        product.setId(id);
        product.setName(slot + " <script>alert(1)</script>");
        product.setCategory(category);
        product.setPrice(new BigDecimal("100000.00"));
        product.setStockQuantity(10);
        product.setIsActive(true);
        return product;
    }

    @Test
    void builderRejectsMalformedAndTamperedSelections() {
        ProductRepository products = mock(ProductRepository.class);
        Product cpu = product(1, "CPU");
        when(products.findById(1)).thenReturn(Optional.of(cpu));
        PcBuilderServiceImpl service = new PcBuilderServiceImpl();
        ReflectionTestUtils.setField(service, "productRepository", products);
        List<List<PcBuildSelectionItemDto>> invalid = List.of(
                Collections.singletonList(null),
                List.of(new PcBuildSelectionItemDto("CPU", null, 1)),
                List.of(new PcBuildSelectionItemDto("CPU", -1, 1)),
                List.of(new PcBuildSelectionItemDto("UNKNOWN", 1, 1)),
                List.of(new PcBuildSelectionItemDto("GPU", 1, 1)),
                List.of(new PcBuildSelectionItemDto("CPU", 1, 0)),
                List.of(new PcBuildSelectionItemDto("CPU", 1, -1)),
                List.of(new PcBuildSelectionItemDto("CPU", 1, 11)),
                List.of(new PcBuildSelectionItemDto("CPU", 1, 2)),
                List.of(new PcBuildSelectionItemDto("CPU", 1, 1), new PcBuildSelectionItemDto("cpu", 1, 1)));
        invalid.forEach(items -> assertThrows(IllegalArgumentException.class, () -> service.evaluateSelection(items)));
        cpu.setIsActive(false);
        assertThrows(IllegalArgumentException.class,
                () -> service.evaluateSelection(List.of(new PcBuildSelectionItemDto("CPU", 1, 1))));
    }

    @Test
    void compatibilityCoversEveryPhysicalRuleAndExactFormFactorTokens() {
        ProductSpecificationRepository repository = mock(ProductSpecificationRepository.class);
        PcCompatibilityServiceImpl service = new PcCompatibilityServiceImpl();
        ReflectionTestUtils.setField(service, "productSpecificationRepository", repository);
        Map<String, PcCompatibilityService.SelectedComponent> selected = new LinkedHashMap<>();
        List<ProductSpecification> specs = new ArrayList<>();
        String[] slots = {"CPU", "MAINBOARD", "RAM", "GPU", "CASE", "COOLER", "PSU"};
        Map<String, Map<String, String>> values = Map.of(
                "CPU", Map.of("socket", "AM5", "ram_type", "DDR5", "tdp_watt", "150"),
                "MAINBOARD", Map.of("socket", "LGA1700", "ram_type", "DDR4", "form_factor", "ATX"),
                "RAM", Map.of("ram_type", "DDR3"),
                "GPU", Map.of("tdp_watt", "300", "gpu_length_mm", "350", "recommended_psu_watt", "750"),
                "CASE", Map.of("supported_form_factors", "Micro-ATX, Mini-ITX", "max_gpu_length_mm", "300", "max_cooler_height_mm", "155"),
                "COOLER", Map.of("supported_sockets", "AM4/LGA1700", "cooler_height_mm", "160", "tdp_support_watt", "100"),
                "PSU", Map.of("psu_wattage", "500"));
        for (int i = 0; i < slots.length; i++) {
            Product product = product(i + 1, slots[i]);
            selected.put(slots[i], new PcCompatibilityService.SelectedComponent(product, 1));
            values.get(slots[i]).forEach((key, value) -> {
                ProductSpecification spec = new ProductSpecification();
                spec.setProduct(product);
                spec.setSpecKey(key);
                spec.setSpecValue(value);
                specs.add(spec);
            });
        }
        when(repository.findByProductIdIn(anyList())).thenReturn(specs);
        CompatibilityResultDto result = service.checkCompatibility(selected);
        assertFalse(result.isCompatible());
        Set<String> codes = new HashSet<>();
        result.getErrors().forEach(issue -> codes.add(issue.getCode()));
        assertEquals(Set.of("SOCKET_MISMATCH", "RAM_MAINBOARD_MISMATCH", "RAM_CPU_MISMATCH", "FORM_FACTOR_MISMATCH",
                "GPU_LENGTH_EXCEEDED", "COOLER_SOCKET_MISMATCH", "COOLER_HEIGHT_EXCEEDED", "PSU_INSUFFICIENT"), codes);
        assertEquals(550, result.getEstimatedWattage());
        assertEquals(750, result.getRecommendedPsuWattage());
        specs.stream().filter(s -> s.getSpecKey().equals("psu_wattage")).forEach(s -> s.setSpecValue("700"));
        assertTrue(service.checkCompatibility(selected).getWarnings().stream()
                .anyMatch(issue -> issue.getCode().equals("PSU_BELOW_RECOMMENDED")));
        specs.stream().filter(s -> s.getSpecKey().equals("form_factor")).forEach(s -> s.setSpecValue("mATX"));
        assertTrue(service.checkCompatibility(selected).getErrors().stream()
                .noneMatch(issue -> issue.getCode().equals("FORM_FACTOR_MISMATCH")));
    }

    @Test
    void selectionAndSavedBuildRollbackAllCartWritesWhenLaterItemFails() {
        for (boolean saved : List.of(false, true)) {
            JdbcDataSource dataSource = new JdbcDataSource();
            dataSource.setURL("jdbc:h2:mem:phase6_" + UUID.randomUUID());
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            // Keep this isolated database alive through its owning connection only.
            try (var connection = dataSource.getConnection()) {
                jdbc.execute("CREATE TABLE cart_test (product_id INT, quantity INT)");
                jdbc.update("INSERT INTO cart_test VALUES (99, 2)");
                ProductRepository products = mock(ProductRepository.class);
                Product cpu = product(1, "CPU");
                Product gpu = product(2, "GPU");
                when(products.findById(1)).thenReturn(Optional.of(cpu));
                when(products.findById(2)).thenReturn(Optional.of(gpu));
                CartService cart = mock(CartService.class);
                doAnswer(inv -> {
                    int id = inv.getArgument(1);
                    if (id == 2) throw new IllegalArgumentException("Insufficient stock including existing cart quantity");
                    jdbc.update("INSERT INTO cart_test VALUES (?, ?)", id, inv.getArgument(2));
                    return null;
                }).when(cart).addProductToCart(anyInt(), anyInt(), anyInt());
                PcBuilderServiceImpl target = new PcBuilderServiceImpl();
                ReflectionTestUtils.setField(target, "productRepository", products);
                ReflectionTestUtils.setField(target, "cartService", cart);
                PcBuildRepository builds = mock(PcBuildRepository.class);
                ReflectionTestUtils.setField(target, "pcBuildRepository", builds);
                PcBuild build = new PcBuild();
                for (Product p : List.of(cpu, gpu)) {
                    PcBuildItem item = new PcBuildItem();
                    item.setSlotType(p.getCategory().getCode());
                    item.setProduct(p);
                    item.setQuantity(1);
                    build.getItems().add(item);
                }
                when(builds.findByIdAndUserId(7, 1)).thenReturn(Optional.of(build));
                ProxyFactory factory = new ProxyFactory(target);
                factory.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(dataSource),
                        new AnnotationTransactionAttributeSource()));
                PcBuilderService service = (PcBuilderService) factory.getProxy();
                assertThrows(IllegalArgumentException.class, () -> {
                    if (saved) service.addSavedBuildToCart(1, 7);
                    else service.addSelectionToCart(1, List.of(new PcBuildSelectionItemDto("CPU", 1, 1),
                            new PcBuildSelectionItemDto("GPU", 2, 1)));
                });
                verify(cart).addProductToCart(1, 1, 1);
                assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM cart_test", Integer.class));
                assertEquals(2, jdbc.queryForObject("SELECT quantity FROM cart_test WHERE product_id=99", Integer.class));
            } catch (java.sql.SQLException ex) {
                throw new AssertionError(ex);
            }
        }
    }

    private Coupon coupon() {
        Coupon coupon = new Coupon();
        coupon.setCode("TEST");
        coupon.setIsActive(true);
        coupon.setDiscountType("PERCENT");
        coupon.setDiscountValue(new BigDecimal("12.5"));
        coupon.setUsedCount(0);
        coupon.setUsageLimit(1);
        coupon.setStartDate(LocalDateTime.now().minusDays(1));
        coupon.setEndDate(LocalDateTime.now().plusDays(1));
        return coupon;
    }

    @Test
    void couponHandlesRoundingLimitsInvalidConfigurationAndDates() {
        CouponRepository repository = mock(CouponRepository.class);
        CouponClientServiceImpl service = new CouponClientServiceImpl();
        ReflectionTestUtils.setField(service, "couponRepository", repository);
        Coupon coupon = coupon();
        when(repository.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(coupon));
        when(repository.findByCodeIgnoreCaseForUpdate("TEST")).thenReturn(Optional.of(coupon));
        assertEquals(new BigDecimal("13.00"), service.previewCoupon("test", new BigDecimal("100")).getDiscountAmount());
        coupon.setDiscountType("FIXED");
        coupon.setDiscountValue(new BigDecimal("999999"));
        assertEquals(BigDecimal.ZERO.setScale(2), service.previewCoupon("test", new BigDecimal("100")).getFinalPrice());
        coupon.setDiscountType("UNKNOWN");
        assertFalse(service.previewCoupon("test", new BigDecimal("100")).isValid());
        coupon.setDiscountType("FIXED");
        coupon.setMaxDiscountAmount(new BigDecimal("-1"));
        assertFalse(service.previewCoupon("test", new BigDecimal("100")).isValid());
        coupon.setMaxDiscountAmount(null);
        coupon.setIsActive(false);
        assertFalse(service.previewCoupon("test", new BigDecimal("100")).isValid());
        coupon.setIsActive(true);
        coupon.setStartDate(LocalDateTime.now().plusDays(1));
        assertFalse(service.previewCoupon("test", new BigDecimal("100")).isValid());
        coupon.setStartDate(LocalDateTime.now().minusDays(1));
        service.consumeCouponForOrder("test", new BigDecimal("100"));
        assertThrows(IllegalArgumentException.class, () -> service.consumeCouponForOrder("test", new BigDecimal("100")));
    }

    @Test
    void chatbotRejectsNonStringAndMissingMessagesWithoutCallingService() {
        ChatAIController controller = new ChatAIController();
        ChatAIService service = mock(ChatAIService.class);
        ReflectionTestUtils.setField(controller, "chatAIService", service);
        assertEquals(400, controller.chatWithAi(null).getStatusCode().value());
        for (Object message : List.of(42, List.of("CPU"), Map.of("text", "CPU"), true, "   ")) {
            assertEquals(400, controller.chatWithAi(Map.of("message", message)).getStatusCode().value());
        }
        verifyNoInteractions(service);
    }

    @Test
    void momoRoundsFinalVndAndProductLocksUseStableOrder() {
        OrderServiceImpl service = new OrderServiceImpl();
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        ReflectionTestUtils.setField(service, "productRepository", products);
        ReflectionTestUtils.setField(service, "orderRepository", orders);
        ReflectionTestUtils.setField(service, "orderDetailRepository", mock(OrderDetailRepository.class));
        Product cpu = product(1, "CPU");
        Product gpu = product(2, "GPU");
        cpu.setPrice(new BigDecimal("100.25"));
        gpu.setPrice(new BigDecimal("100.25"));
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(cpu));
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(gpu));
        when(orders.save(any())).thenAnswer(inv -> { Order o = inv.getArgument(0); o.setId(7); return o; });
        User user = new User();
        user.setId(1);
        List<CartProduct> items = new ArrayList<>();
        for (Product product : List.of(gpu, cpu)) {
            CartProduct item = new CartProduct();
            item.setProductId(product.getId());
            item.setQuantity(1);
            items.add(item);
        }
        Order order = service.createOrderFromCart(user, "TEST", items, new BigDecimal("200.50"),
                "MOMO", "Test shipping address", null, null, null);
        assertEquals(new BigDecimal("200.50"), order.getSubtotalPrice());
        assertEquals(201L, order.getFinalPrice().longValueExact());
        var sequence = inOrder(products);
        sequence.verify(products).findByIdForUpdate(1);
        sequence.verify(products).findByIdForUpdate(2);
        when(orders.findByIdForUpdate(7)).thenReturn(Optional.of(order));
        CouponClientService coupons = mock(CouponClientService.class);
        ReflectionTestUtils.setField(service, "couponClientService", coupons);
        Coupon coupon = coupon();
        coupon.setId(3);
        order.setCoupon(coupon);
        service.cancelOrder(7);
        assertThrows(RuntimeException.class, () -> service.cancelOrder(7));
        verify(coupons, times(1)).releaseCouponUsage(3);
    }

    @Test
    void failedMomoIpnReleasesCouponAndStockOnlyOnce() {
        MomoConfig config = new MomoConfig();
        config.setPartnerCode("TEST");
        config.setAccessKey("test-access");
        config.setSecretKey("test-secret");
        config.setEndpoint("https://example.invalid");
        MomoPaymentServiceImpl service = spy(new MomoPaymentServiceImpl());
        ReflectionTestUtils.setField(service, "momoConfig", config);
        // Signature verification has dedicated Phase2 tests; exercise compensation here.
        doReturn(true).when(service).verifySignature(anyString(), any());
        OrderRepository orders = mock(OrderRepository.class);
        TransactionHistoryRepository histories = mock(TransactionHistoryRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        CouponClientService coupons = mock(CouponClientService.class);
        ReflectionTestUtils.setField(service, "orderRepository", orders);
        ReflectionTestUtils.setField(service, "transactionHistoryRepository", histories);
        ReflectionTestUtils.setField(service, "productRepository", products);
        ReflectionTestUtils.setField(service, "couponClientService", coupons);
        Order order = new Order();
        order.setId(7);
        order.setPaymentMethod("MOMO");
        order.setFinalPrice(new BigDecimal("100"));
        Coupon coupon = coupon();
        coupon.setId(3);
        order.setCoupon(coupon);
        OrderDetail detail = new OrderDetail();
        detail.setProductId(1);
        detail.setQuantity(2);
        order.setOrderDetails(List.of(detail));
        Product product = product(1, "CPU");
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(orders.findByOrderCodeForUpdate("TEST")).thenReturn(Optional.of(order));
        MomoIPNRequest ipn = new MomoIPNRequest("TEST", "TEST", "request", 100L,
                "Test", "wallet", 123L, 1006, "Failed", "qr", 1000L, "", "test");
        assertTrue(service.handleIPNCallback(ipn));
        assertFalse(service.handleIPNCallback(ipn));
        assertEquals(12, product.getStockQuantity());
        assertEquals("FAILED", order.getPaymentStatus());
        verify(coupons, times(1)).releaseCouponUsage(3);
        verify(histories, times(1)).save(any());
    }

    @Test
    void checkoutRejectsOverlappingRequestsButAllowsRetryAfterFailure() throws Exception {
        var controller = new ClientCartController();
        var current = mock(CurrentUserHelper.class);
        var carts = mock(CartService.class);
        ReflectionTestUtils.setField(controller, "cartService", carts);
        ReflectionTestUtils.setField(controller, "currentUserHelper", current);
        when(current.getCurrentUserId()).thenReturn(1);
        var entered = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        when(carts.getCartItems(1)).thenAnswer(call -> {
            entered.countDown();
            release.await();
            throw new IllegalStateException("Cart read failed");
        }).thenReturn(List.of());
        java.util.concurrent.Callable<String> checkout = () -> controller.proceedCheckout(
                "Test delivery address", null, null, "COD", null, new MockHttpSession(),
                new RedirectAttributesModelMap());
        try (var executor = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            var first = executor.submit(checkout);
            try {
                assertTrue(entered.await(10, java.util.concurrent.TimeUnit.SECONDS));
                assertEquals("redirect:/orders", checkout.call());
            } finally {
                release.countDown();
            }
            assertEquals("redirect:/cart/checkout", first.get());
            assertEquals("redirect:/cart", checkout.call());
        }
    }

    @Test
    void paymentUrlFailureCancelsCouponOrderAndRetainsCart() throws Exception {
        ClientCartController controller = new ClientCartController();
        CartService carts = mock(CartService.class);
        OrderService orders = mock(OrderService.class);
        MomoPaymentService payment = mock(MomoPaymentService.class);
        CurrentUserHelper current = mock(CurrentUserHelper.class);
        ReflectionTestUtils.setField(controller, "cartService", carts);
        ReflectionTestUtils.setField(controller, "orderService", orders);
        ReflectionTestUtils.setField(controller, "momoPaymentService", payment);
        ReflectionTestUtils.setField(controller, "currentUserHelper", current);
        when(current.getCurrentUserId()).thenReturn(1);
        CartProduct item = new CartProduct();
        item.setProductId(1);
        item.setQuantity(1);
        when(carts.getCartItems(1)).thenReturn(List.of(item));
        when(carts.calculateCartTotal(1)).thenReturn(new BigDecimal("100"));
        User user = new User();
        user.setId(1);
        when(orders.findUserById(1)).thenReturn(user);
        Order order = new Order();
        order.setId(7);
        when(orders.createOrderFromCart(eq(user), anyString(), anyList(), any(), eq("MOMO"),
                anyString(), any(), any(), eq("TEST"))).thenReturn(order);
        when(payment.createPaymentUrl(order)).thenThrow(new IllegalStateException("Gateway unavailable"));
        assertEquals("redirect:/cart/checkout", controller.proceedCheckout("Test delivery address", null, null,
                "MOMO", "TEST", new MockHttpSession(), new RedirectAttributesModelMap()));
        verify(orders, times(1)).cancelOrder(7);
        verify(carts, never()).clearCart(anyInt());
    }
}
