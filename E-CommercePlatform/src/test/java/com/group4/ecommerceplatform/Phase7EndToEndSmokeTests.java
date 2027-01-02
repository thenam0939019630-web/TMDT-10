package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.entities.PcBuild;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.controllers.client.ClientCartController;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import com.group4.ecommerceplatform.repositories.PcBuildRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end read-only smoke and release-hygiene checks across Phases 2-7.
 * Never mutates PCGearDB or Assignment_1.
 */
@SpringBootTest
class Phase7EndToEndSmokeTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PcBuildRepository pcBuildRepository;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mvc;
    private User customer;
    private User admin;
    private CustomUserDetails customerDetails;
    private CustomUserDetails adminDetails;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        customer = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        admin = userRepository.findByEmail("admin@pcgear.vn").orElseThrow();
        customerDetails = new CustomUserDetails(customer);
        adminDetails = new CustomUserDetails(admin);
    }

    @Test
    void legacyUnusedTemplatesAreRemoved() {
        assertFalse(new ClassPathResource("templates/auth/example.html").exists());
        assertFalse(new ClassPathResource("templates/client/chart.html").exists());
        assertFalse(new ClassPathResource("templates/client/payment-result.html").exists());
        assertFalse(new ClassPathResource("static/client/payment-result.css").exists());
        assertFalse(new ClassPathResource("templates/index.html").exists());
    }

    @Test
    void configurationAndEnvExampleContainNoHardcodedSecrets() throws Exception {
        Path appProps = Path.of("src/main/resources/application.properties");
        String propsContent = Files.readString(appProps);
        assertTrue(propsContent.contains("${DB_PASSWORD:}"));
        assertTrue(propsContent.contains("${GEMINI_API_KEY:}"));
        assertTrue(propsContent.contains("${MOMO_SECRET_KEY:}"));
        assertFalse(propsContent.contains("AIzaSy"));
        assertFalse(propsContent.contains("MOMO_PARTNER_CODE=MOMO"));

        Path envExample = Path.of("..", ".env.example");
        assertTrue(Files.exists(envExample), ".env.example must exist at repo root");
        String envContent = Files.readString(envExample);
        assertTrue(envContent.contains("DB_URL="));
        assertTrue(envContent.contains("GEMINI_API_KEY="));
        assertTrue(envContent.contains("MOMO_SECRET_KEY="));
        assertFalse(envContent.contains("AIzaSy"));
    }

    @Test
    void allPublicClientAndErrorPagesRenderWithoutLegacyBranding() throws Exception {
        Product sampleProduct = productRepository.findBySku("CPU-AMD-7600").orElseThrow();
        String[] publicPaths = {
                "/",
                "/products",
                "/products/" + sampleProduct.getId(),
                "/pc-builder",
                "/auth/login",
                "/auth/register",
                "/error/403"
        };

        for (String path : publicPaths) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("PCGear")))
                    .andExpect(content().string(not(containsString("TechStore"))))
                    .andExpect(content().string(not(containsString("laptop_mac"))));
        }

        // Custom 404 page renders PCGear Store branding
        mvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("PCGear")))
                .andExpect(content().string(not(containsString("TechStore"))));
    }

    @Test
    void authenticatedCustomerJourneyPagesRenderCleanly() throws Exception {
        Order sampleOrder = orderRepository.findByUserOrderByCreatedAtDesc(customer).getFirst();
        PcBuild sampleBuild = pcBuildRepository.findByUserIdOrderByUpdatedAtDesc(customer.getId()).getFirst();

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", customer);
        session.setAttribute("userId", customer.getId());
        session.setAttribute("userName", customer.getFullName());
        session.setAttribute("userRole", customer.getRole());

        String[] userPaths = {
                "/cart",
                "/orders",
                "/orders/" + sampleOrder.getId(),
                "/pc-builder/my-builds",
                "/pc-builder?buildId=" + sampleBuild.getId()
        };

        for (String path : userPaths) {
            mvc.perform(get(path).with(user(customerDetails)).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("PCGear")))
                    .andExpect(content().string(not(containsString("TechStore"))))
                    .andExpect(content().string(not(containsString("laptop_mac"))));
        }
    }

    @Test
    void documentedDevelopmentPasswordsMatchAllSeededAccounts() {
        assertTrue(passwordEncoder.matches("Admin@123", admin.getPassword()));
        for (String email : new String[]{"khach1@pcgear.vn", "khach2@pcgear.vn", "khach3@pcgear.vn"}) {
            assertTrue(passwordEncoder.matches("User@123", userRepository.findByEmail(email).orElseThrow().getPassword()), email);
        }
    }

    @Test
    void finalJourneyRejectsGuestCheckoutAndSupportsOfflineChatAndSockJs() throws Exception {
        mvc.perform(get("/cart/checkout")).andExpect(redirectedUrl("/auth/login"));
        mvc.perform(post("/chat").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tư vấn CPU\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/pc-builder")));
        mvc.perform(get("/ws-chat/info").with(user(customerDetails)).header("Origin", "http://localhost"))
                .andExpect(status().isOk());
    }

    @Test
    void paymentTerminalPagesRenderFromStoredStatusWithoutCallingGateway() throws Exception {
        Order paidOrder = orderRepository.findByUserOrderByCreatedAtDesc(customer).stream()
                .filter(order -> "MOMO".equals(order.getPaymentMethod()) && "PAID".equals(order.getPaymentStatus()))
                .findFirst().orElseThrow();
        mvc.perform(get("/payment/momo/success").param("orderId", paidOrder.getId().toString())
                        .with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("client/payment-success"))
                .andExpect(content().string(containsString(paidOrder.getOrderCode())))
                .andExpect(content().string(not(containsString("gửi email xác nhận"))));
        mvc.perform(get("/payment/momo/return").param("orderId", paidOrder.getOrderCode())
                        .param("resultCode", "999").with(user(customerDetails)))
                .andExpect(redirectedUrl("/payment/momo/success?orderId=" + paidOrder.getId()));
        mvc.perform(get("/payment/momo/return").param("orderId", "PHASE7-NONEXISTENT")
                        .with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("client/payment-failed"))
                .andExpect(content().string(containsString("Không tìm thấy đơn hàng thanh toán")));
    }

    @Test
    @Transactional(readOnly = true)
    void checkoutRendersPaymentChoicesCouponAndCsrf() throws Exception {
        // PCGearDB intentionally has no seeded carts. Render the populated checkout
        // using a mock cart service and a real read-only product, never a DB insert.
        var controller = new ClientCartController();
        var cartService = mock(CartService.class);
        var currentUser = mock(CurrentUserHelper.class);
        var item = new CartProduct();
        item.setProduct(productRepository.findBySku("CPU-AMD-7600").orElseThrow());
        item.setProductId(item.getProduct().getId());
        item.setQuantity(1);
        when(currentUser.getCurrentUserId()).thenReturn(customer.getId());
        when(cartService.getCartItems(customer.getId())).thenReturn(List.of(item));
        when(cartService.calculateCartTotal(customer.getId())).thenReturn(item.getProduct().getPrice());
        when(cartService.getCartItemCount(customer.getId())).thenReturn(1);
        ReflectionTestUtils.setField(controller, "cartService", cartService);
        ReflectionTestUtils.setField(controller, "currentUserHelper", currentUser);
        ReflectionTestUtils.setField(controller, "couponClientService", webContext.getBean(CouponClientService.class));
        var resolver = new org.thymeleaf.spring6.view.ThymeleafViewResolver();
        resolver.setTemplateEngine(webContext.getBean(org.thymeleaf.spring6.SpringTemplateEngine.class));
        resolver.setCharacterEncoding("UTF-8");
        var checkoutMvc = MockMvcBuilders.standaloneSetup(controller).setViewResolvers(resolver)
                .apply(springSecurity(webContext.getBean(FilterChainProxy.class))).build();
        checkoutMvc.perform(get("/cart/checkout").with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("client/checkout"))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("value=\"COD\"")))
                .andExpect(content().string(containsString("value=\"BANK_TRANSFER\"")))
                .andExpect(content().string(not(containsString("value=\"MOMO\""))))
                .andExpect(content().string(containsString("name=\"couponCode\"")));

        when(cartService.getCartItems(customer.getId())).thenReturn(List.of());
        checkoutMvc.perform(get("/cart/checkout").with(user(customerDetails)))
                .andExpect(redirectedUrl("/cart"));
    }

    @Test
    void localStylesAndScriptsReferencedByTemplatesExist() throws Exception {
        var pattern = java.util.regex.Pattern.compile(
                "(?:href|src)=[\"'](?:@\\{)?(/(?:client|admin/assets|css|js|images)/[\\w./-]+)");
        try (var paths = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path template : paths.filter(path -> path.toString().endsWith(".html")).toList()) {
                var matches = pattern.matcher(Files.readString(template));
                while (matches.find()) {
                    String resource = "static" + matches.group(1);
                    assertTrue(new ClassPathResource(resource).exists(), template + " references missing " + resource);
                }
            }
        }
    }

    @Test
    @Tag("sqlserver")
    void databaseStatusIsReadableWithoutBusinessWrites() throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            connection.setReadOnly(true);
            assertEquals(System.getenv().getOrDefault("PCGEAR_TEST_CATALOG", "PCGearDB"), connection.getCatalog());
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE='BASE TABLE' AND TABLE_SCHEMA='dbo'")) {
                assertTrue(result.next());
                assertEquals(18, result.getInt(1));
            }
            for (String table : new String[]{"users", "categories", "brands", "products", "product_images",
                    "product_specifications", "carts", "cart_products", "coupons", "orders", "order_details",
                    "transaction_histories", "reviews", "messages", "pc_builds", "pc_build_items"}) {
                try (var result = statement.executeQuery("SELECT COUNT_BIG(*) FROM dbo." + table)) {
                    assertTrue(result.next());
                    System.out.printf("PHASE7_DB PCGearDB.%s=%d%n", table, result.getLong(1));
                }
            }
            try (var result = statement.executeQuery("SELECT name, state_desc FROM sys.databases WHERE name IN ('PCGearDB', 'Assignment_1') ORDER BY name")) {
                while (result.next()) {
                    assertEquals("ONLINE", result.getString(2));
                    System.out.printf("PHASE7_DB %s=%s%n", result.getString(1), result.getString(2));
                }
            }
        }
    }

    @Test
    void authenticatedAdminPagesRenderCleanly() throws Exception {
        Order sampleOrder = orderRepository.findAll().getFirst();
        String[] adminPaths = {
                "/admin/dashboard",
                "/admin/products",
                "/admin/categories",
                "/admin/brands",
                "/admin/orders",
                "/admin/orders/detail/" + sampleOrder.getId(),
                "/admin/coupons",
                "/admin/users",
                "/admin/messages"
        };

        for (String path : adminPaths) {
            mvc.perform(get(path).with(user(adminDetails)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("TechStore"))));
        }
    }
}
