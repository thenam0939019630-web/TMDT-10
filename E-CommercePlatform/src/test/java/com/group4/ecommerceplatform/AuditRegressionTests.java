package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.controllers.admin.OrderController;
import com.group4.ecommerceplatform.controllers.client.ClientOrderController;
import com.group4.ecommerceplatform.controllers.client.ClientReviewController;
import com.group4.ecommerceplatform.controllers.socket.ChatController;
import com.group4.ecommerceplatform.dto.ChartDataDto;
import com.group4.ecommerceplatform.dto.ChatMessageDto;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.exceptions.GlobalExceptionHandler;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.admin.impl.ChartService;
import com.group4.ecommerceplatform.services.client.ReviewService;
import com.group4.ecommerceplatform.services.client.impl.CartServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.ReviewServiceImpl;
import com.group4.ecommerceplatform.services.socket.ChatService;
import jakarta.persistence.Column;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Portable H2/SQL Server schema, dashboard, order-lifecycle, cart, review, and chat regression tests.
 * Never mutates PCGearDB or Assignment_1.
 */
@SpringBootTest
class AuditRegressionTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ChartService chartService;

    private MockMvc mvc;
    private CustomUserDetails adminDetails;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        User admin = userRepository.findByEmail("admin@pcgear.vn").orElseThrow();
        adminDetails = new CustomUserDetails(admin);
    }

    @Test
    void portableSchemaMetadataMatchesAllSixteenEntitiesAndMoneyPrecision() throws Exception {
        assertEquals(16, entityManagerFactory.getMetamodel().getEntities().size());
        try (var connection = dataSource.getConnection()) {
            connection.setReadOnly(true);
            String catalog = connection.getCatalog();
            String schema = connection.getSchema();
            var meta = connection.getMetaData();
            for (var entity : entityManagerFactory.getMetamodel().getEntities()) {
                var type = entity.getJavaType();
                String table = type.getAnnotation(Table.class).name();
                String lookupTable = meta.storesUpperCaseIdentifiers()
                        ? table.toUpperCase(Locale.ROOT)
                        : table.toLowerCase(Locale.ROOT);
                Set<String> expected = new HashSet<>();
                Set<String> actual = new HashSet<>();
                for (var field : type.getDeclaredFields()) {
                    Column column = field.getAnnotation(Column.class);
                    JoinColumn join = field.getAnnotation(JoinColumn.class);
                    if (column != null) expected.add(column.name().isBlank() ? field.getName() : column.name());
                    else if (join != null) expected.add(join.name());
                    else if (field.isAnnotationPresent(Id.class)) expected.add(field.getName());
                }
                try (var columns = meta.getColumns(catalog, schema, lookupTable, null)) {
                    while (columns.next()) {
                        String name = columns.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                        actual.add(name);
                        for (var field : type.getDeclaredFields()) {
                            Column column = field.getAnnotation(Column.class);
                            if (column != null && column.name().equals(name) && field.getType() == BigDecimal.class) {
                                assertEquals(18, columns.getInt("COLUMN_SIZE"), table + "." + name);
                                assertEquals(2, columns.getInt("DECIMAL_DIGITS"), table + "." + name);
                            }
                        }
                    }
                }
                assertEquals(expected, actual, "Columns for " + table);
            }
        }
    }

    @Test
    void portableSeededUsersAllUseBcryptHashes() {
        List<User> allUsers = userRepository.findAll();
        assertFalse(allUsers.isEmpty());
        for (User u : allUsers) {
            String pwd = u.getPassword();
            assertNotNull(pwd, u.getEmail());
            assertTrue(pwd.startsWith("$2a$") || pwd.startsWith("$2b$") || pwd.startsWith("$2y$"),
                    "Non-BCrypt password hash for " + u.getEmail());
        }
    }

    @Test
    void dashboardStatsQueriesAggregatePaidNonCancelledOrdersPortablyAndSupportFutureYears() throws Exception {
        List<Order> allOrders = orderRepository.findAll();
        Order paidOrder = allOrders.stream()
                .filter(o -> "PAID".equals(o.getPaymentStatus()) && !"CANCELLED".equals(o.getShippingStatus()))
                .findFirst()
                .orElseThrow();

        int month = paidOrder.getCreatedAt().getMonthValue();
        int year = paidOrder.getCreatedAt().getYear();

        double expectedRevenue = allOrders.stream()
                .filter(o -> o.getCreatedAt().getMonthValue() == month && o.getCreatedAt().getYear() == year)
                .filter(o -> "PAID".equals(o.getPaymentStatus()) && !"CANCELLED".equals(o.getShippingStatus()))
                .map(Order::getFinalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .doubleValue();

        long expectedOrderCount = allOrders.stream()
                .filter(o -> o.getCreatedAt().getMonthValue() == month && o.getCreatedAt().getYear() == year)
                .count();

        List<ChartDataDto> revenue = chartService.getRevenueChartData(month, year);
        assertFalse(revenue.isEmpty());
        for (ChartDataDto point : revenue) {
            assertTrue(point.getLabel().matches("\\d{2}-\\d{2}"), "Unexpected revenue label: " + point.getLabel());
        }
        double actualRevenue = revenue.stream().mapToDouble(ChartDataDto::getValue).sum();
        assertEquals(expectedRevenue, actualRevenue, 0.01);

        List<ChartDataDto> topProducts = chartService.getTopProductChartData(month, year);
        assertFalse(topProducts.isEmpty());
        assertTrue(topProducts.size() <= 5);

        List<ChartDataDto> categories = chartService.getCategorySalesData(month, year);
        assertFalse(categories.isEmpty());

        assertEquals((int) expectedOrderCount, chartService.getTotalOrdersInMonth(month, year));
        assertTrue(chartService.exportDashboardToExcel(month, year).readAllBytes().length > 0);

        // Year dropdown must include years beyond 2026 and invalid export parameters must return 400
        mvc.perform(get("/admin/dashboard").param("month", "1").param("year", "2027").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedYear", 2027))
                .andExpect(content().string(containsString("value=\"2027\"")));

        mvc.perform(get("/admin/dashboard/export").param("month", "0").param("year", "2027").with(user(adminDetails)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chartServiceFormatsDayMonthTuplesAndPreservesTwoColumnCompatibility() {
        StatsRepository repo = mock(StatsRepository.class);
        ChartService service = new ChartService();
        ReflectionTestUtils.setField(service, "statsRepo", repo);

        when(repo.getMonthlyRevenueRaw(1, 2027)).thenReturn(List.of(
                new Object[]{5, 1, new BigDecimal("100000.00")},
                new Object[]{15, 1, new BigDecimal("250000.00")}
        ));
        List<ChartDataDto> formatted = service.getRevenueChartData(1, 2027);
        assertEquals(2, formatted.size());
        assertEquals("05-01", formatted.get(0).getLabel());
        assertEquals(100000.0, formatted.get(0).getValue(), 0.01);
        assertEquals("15-01", formatted.get(1).getLabel());
        assertEquals(250000.0, formatted.get(1).getValue(), 0.01);

        when(repo.getMonthlyRevenueRaw(2, 2027)).thenReturn(List.<Object[]>of(
                new Object[]{"09-02", new BigDecimal("50000.00")}
        ));
        List<ChartDataDto> legacy = service.getRevenueChartData(2, 2027);
        assertEquals(1, legacy.size());
        assertEquals("09-02", legacy.getFirst().getLabel());
        assertEquals(50000.0, legacy.getFirst().getValue(), 0.01);
    }

    @Test
    void orderCancellationHelperAndNullSafePaymentStatusLabelCoverAllStates() {
        Order order = new Order();
        order.setPaymentMethod("COD");
        order.setPaymentStatus("PENDING");
        order.setShippingStatus("PENDING");
        assertTrue(order.canCancelBeforeShipping());

        order.setShippingStatus("PROCESSING");
        assertTrue(order.canCancelBeforeShipping());

        order.setPaymentStatus("UNPAID");
        assertTrue(order.canCancelBeforeShipping());

        order.setShippingStatus("PACKAGING");
        assertFalse(order.canCancelBeforeShipping());

        order.setShippingStatus("PENDING");
        order.setPaymentStatus("PAID");
        assertFalse(order.canCancelBeforeShipping());

        order.setPaymentMethod("MOMO");
        order.setPaymentStatus("PENDING");
        assertTrue(order.canCancelBeforeShipping());

        order.setPaymentStatus("UNPAID");
        assertFalse(order.canCancelBeforeShipping());

        order.setPaymentStatus(null);
        assertEquals("Không xác định", order.getPaymentStatusLabel());
        order.setPaymentStatus("UNPAID");
        assertEquals("Chưa thanh toán", order.getPaymentStatusLabel());
        order.setPaymentStatus("REFUNDED");
        assertEquals("Đã hoàn tiền", order.getPaymentStatusLabel());
        order.setPaymentStatus("FAILED");
        assertEquals("Thanh toán thất bại", order.getPaymentStatusLabel());
    }

    @Test
    void cartServiceRejectsInactiveProductOnUpdateAndHandlesNullFieldsSafely() {
        CartServiceImpl service = new CartServiceImpl();
        CartRepository carts = mock(CartRepository.class);
        CartProductRepository items = mock(CartProductRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        ReflectionTestUtils.setField(service, "cartRepository", carts);
        ReflectionTestUtils.setField(service, "cartProductRepository", items);
        ReflectionTestUtils.setField(service, "productRepository", products);

        Cart cart = new Cart();
        cart.setId(3);
        Product inactive = new Product();
        inactive.setId(2);
        inactive.setIsActive(false);
        inactive.setStockQuantity(10);
        CartProduct existing = new CartProduct();
        existing.setCartId(3);
        existing.setProductId(2);
        existing.setQuantity(1);

        when(carts.findByUserId(1)).thenReturn(Optional.of(cart));
        when(items.findByCartIdAndProductId(3, 2)).thenReturn(Optional.of(existing));
        when(products.findById(2)).thenReturn(Optional.of(inactive));

        assertThrows(IllegalArgumentException.class, () -> service.updateProductQuantity(1, 2, 2));

        inactive.setIsActive(null);
        assertThrows(IllegalArgumentException.class, () -> service.addProductToCart(1, 2, 1));

        inactive.setIsActive(true);
        inactive.setStockQuantity(null);
        assertThrows(IllegalArgumentException.class, () -> service.addProductToCart(1, 2, 1));
    }

    @Test
    void reviewSubmitHandlesNullOrShortTrimmedBodyAndReturns404ForMissingOrder() throws Exception {
        ClientReviewController controller = new ClientReviewController();
        ReviewService service = mock(ReviewService.class);
        CurrentUserHelper helper = mock(CurrentUserHelper.class);
        ReflectionTestUtils.setField(controller, "reviewService", service);
        ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        when(helper.getCurrentUserId()).thenReturn(1);

        assertEquals(400, controller.submitReview(null, new MockHttpSession()).getStatusCode().value());

        MockMvc reviewMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        reviewMvc.perform(post("/reviews/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":1,\"productId\":1,\"rating\":5,\"comment\":\"    abc    \"}"))
                .andExpect(status().isBadRequest());

        when(service.submitReview(1, 999, 1, 5, "Valid review comment text"))
                .thenThrow(new NotFoundException("Không tìm thấy đơn hàng"));

        reviewMvc.perform(post("/reviews/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":999,\"productId\":1,\"rating\":5,\"comment\":\"Valid review comment text\"}"))
                .andExpect(status().isNotFound());

        // Verify ReviewServiceImpl throws NotFoundException for missing order
        ReviewServiceImpl realService = new ReviewServiceImpl();
        UserRepository users = mock(UserRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        ReflectionTestUtils.setField(realService, "userRepository", users);
        ReflectionTestUtils.setField(realService, "orderRepository", orders);
        User u = new User();
        u.setId(1);
        when(users.findById(1)).thenReturn(Optional.of(u));
        when(orders.findById(999)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> realService.submitReview(1, 999, 1, 5, "Valid review comment text"));
    }

    @Test
    void chatServiceAndControllerRejectOverflowingLongUserIds() {
        ChatService chatService = new ChatService();
        ChatMessageRepository msgRepo = mock(ChatMessageRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        ReflectionTestUtils.setField(chatService, "chatMessageRepository", msgRepo);
        ReflectionTestUtils.setField(chatService, "userRepository", userRepo);

        assertTrue(chatService.getChatHistory(4294967297L).isEmpty());
        assertTrue(chatService.getChatHistory(0L).isEmpty());
        assertTrue(chatService.getChatHistory(-5L).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> chatService.saveMessage(
                ChatMessageDto.builder().senderId(4294967297L).content("hello").build()));
        verifyNoInteractions(msgRepo, userRepo);

        ChatController chatController = new ChatController();
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        ChatService mockChatService = mock(ChatService.class);
        CurrentUserHelper helper = mock(CurrentUserHelper.class);
        ReflectionTestUtils.setField(chatController, "messagingTemplate", template);
        ReflectionTestUtils.setField(chatController, "chatService", mockChatService);
        ReflectionTestUtils.setField(chatController, "currentUserHelper", helper);
        ReflectionTestUtils.setField(chatController, "userRepository", userRepo);

        User admin = new User();
        admin.setId(1);
        admin.setEmail("admin@pcgear.vn");
        admin.setFullName("Admin");
        admin.setRole("ADMIN");
        admin.setIsActive(true);
        var adminAuth = new UsernamePasswordAuthenticationToken(
                new CustomUserDetails(admin), null, new CustomUserDetails(admin).getAuthorities());
        when(helper.isAdmin(adminAuth)).thenReturn(true);
        when(helper.getCurrentUser(adminAuth)).thenReturn(Optional.of(admin));

        ChatMessageDto overflowReply = ChatMessageDto.builder()
                .receiverId(4294967297L)
                .content("Reply")
                .build();
        assertThrows(IllegalArgumentException.class, () -> chatController.sendToUser(overflowReply, adminAuth));
        verifyNoInteractions(userRepo, mockChatService, template);
    }

    @Test
    void adminOrderListAndClientOrderViewsRenderUnpaidMomoAndCancelledStatesCleanly() throws Exception {
        ThymeleafViewResolver resolver = new ThymeleafViewResolver();
        resolver.setTemplateEngine(webContext.getBean(SpringTemplateEngine.class));
        resolver.setCharacterEncoding("UTF-8");

        // 1. Admin order list: unpaid MoMo hides advance form but renders read-only status badge; COD UNPAID shows label
        OrderController adminController = new OrderController();
        var adminOrderService = mock(com.group4.ecommerceplatform.services.admin.OrderService.class);
        ReflectionTestUtils.setField(adminController, "orderService", adminOrderService);

        Order unpaidMomo = new Order();
        unpaidMomo.setId(101);
        unpaidMomo.setOrderCode("MOMO-PENDING-101");
        unpaidMomo.setPaymentMethod("MOMO");
        unpaidMomo.setPaymentStatus("PENDING");
        unpaidMomo.setShippingStatus("PENDING");
        unpaidMomo.setFinalPrice(new BigDecimal("1000000.00"));
        unpaidMomo.setShippingAddress("123 Le Loi");
        unpaidMomo.setCreatedAt(LocalDateTime.now());

        Order unpaidCod = new Order();
        unpaidCod.setId(102);
        unpaidCod.setOrderCode("COD-UNPAID-102");
        unpaidCod.setPaymentMethod("COD");
        unpaidCod.setPaymentStatus("UNPAID");
        unpaidCod.setShippingStatus("PENDING");
        unpaidCod.setFinalPrice(new BigDecimal("500000.00"));
        unpaidCod.setShippingAddress("456 Nguyen Trai");
        unpaidCod.setCreatedAt(LocalDateTime.now());

        when(adminOrderService.getOrderList(anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(unpaidMomo, unpaidCod)));

        MockMvc adminMvc = MockMvcBuilders.standaloneSetup(adminController).setViewResolvers(resolver).build();
        adminMvc.perform(get("/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/admin/orders/to-next-handle-status/101"))))
                .andExpect(content().string(containsString("Chờ thanh toán MoMo")))
                .andExpect(content().string(containsString("/admin/orders/to-next-handle-status/102")))
                .andExpect(content().string(containsString("Chưa thanh toán")));

        // 2. Client order list & detail: COD UNPAID shows label + cancel button; CANCELLED detail shows cancelled message
        ClientOrderController clientController = new ClientOrderController();
        var clientOrderService = mock(com.group4.ecommerceplatform.services.client.OrderService.class);
        CurrentUserHelper helper = mock(CurrentUserHelper.class);
        ReflectionTestUtils.setField(clientController, "orderService", clientOrderService);
        ReflectionTestUtils.setField(clientController, "currentUserHelper", helper);
        when(helper.getCurrentUserId()).thenReturn(2);
        when(clientOrderService.getOrdersByUserId(2)).thenReturn(List.of(unpaidCod));

        Order cancelledOrder = new Order();
        cancelledOrder.setId(103);
        cancelledOrder.setOrderCode("COD-CANCELLED-103");
        cancelledOrder.setPaymentMethod("COD");
        cancelledOrder.setPaymentStatus("CANCELLED");
        cancelledOrder.setShippingStatus("CANCELLED");
        cancelledOrder.setSubtotalPrice(new BigDecimal("500000.00"));
        cancelledOrder.setDiscountAmount(BigDecimal.ZERO);
        cancelledOrder.setFinalPrice(new BigDecimal("500000.00"));
        cancelledOrder.setShippingAddress("456 Nguyen Trai");
        cancelledOrder.setCreatedAt(LocalDateTime.now());
        when(clientOrderService.getOrderDetail(103, 2)).thenReturn(cancelledOrder);

        var clientResolver = new org.thymeleaf.spring6.view.ThymeleafViewResolver();
        clientResolver.setTemplateEngine(webContext.getBean(SpringTemplateEngine.class));
        clientResolver.setCharacterEncoding("UTF-8");
        MockMvc clientMvc = MockMvcBuilders.standaloneSetup(clientController).setViewResolvers(clientResolver).build();
        clientMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa thanh toán")))
                .andExpect(content().string(containsString("/orders/102/cancel")));

        clientMvc.perform(get("/orders/103"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã hủy vận chuyển")))
                .andExpect(content().string(not(containsString("class=\"shipping-progress\""))));
    }
}
