package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.admin.impl.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class Phase5AdminTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    private MockMvc mvc;
    private CustomUserDetails adminDetails;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        User admin = userRepository.findByEmail("admin@pcgear.vn").orElseThrow();
        User customer = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        adminDetails = new CustomUserDetails(admin);
        userDetails = new CustomUserDetails(customer);
    }

    @Test
    void adminCanAccessAllNewAndUpgradedAdminPagesAndUserGetsForbidden() throws Exception {
        Order sampleOrder = orderRepository.findAll().getFirst();
        String[] adminRoutes = {
                "/admin/brands",
                "/admin/brands/create",
                "/admin/brands/detail/1",
                "/admin/users",
                "/admin/coupons",
                "/admin/coupons/create",
                "/admin/coupons/detail/1",
                "/admin/categories",
                "/admin/categories/create",
                "/admin/categories/detail/1",
                "/admin/products",
                "/admin/products/create",
                "/admin/products/detail/1",
                "/admin/orders",
                "/admin/orders/detail/" + sampleOrder.getId()
        };

        for (String route : adminRoutes) {
            mvc.perform(get(route).with(user(adminDetails)))
                    .andExpect(status().isOk())
                    .andDo(result -> {
                        var forms = java.util.regex.Pattern.compile("(?is)<form\\b[^>]*method=\"post\"[^>]*>.*?</form>")
                                .matcher(result.getResponse().getContentAsString());
                        while (forms.find()) assertTrue(forms.group().contains("name=\"_csrf\""), route);
                    });

            mvc.perform(get(route)).andExpect(redirectedUrl("/auth/login"));

            mvc.perform(get(route).with(user(userDetails)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void everyAdminMutationBlocksAnonymousAndCustomerEvenWithCsrf() throws Exception {
        String[] routes = {"/admin/brands", "/admin/brands/update/1", "/admin/brands/delete/1", "/admin/brands/toggle/1",
                "/admin/categories", "/admin/categories/update/1", "/admin/categories/delete/1", "/admin/categories/toggle/1",
                "/admin/coupons", "/admin/coupons/update/1", "/admin/coupons/toggle/1", "/admin/users/toggle/1",
                "/admin/products", "/admin/products/update/1", "/admin/products/toggle/1",
                "/admin/orders/change-status/1/PAID", "/admin/orders/to-next-handle-status/1"};
        for (String route : routes) {
            mvc.perform(post(route).with(csrf())).andExpect(redirectedUrl("/auth/login"));
            mvc.perform(post(route).with(csrf()).with(user(userDetails))).andExpect(status().isForbidden());
            mvc.perform(post(route).with(user(adminDetails))).andExpect(status().isForbidden());
        }
    }

    @Test
    void missingOrderMutationReturns404WithoutWriting() throws Exception {
        for (String route : new String[]{"/admin/orders/change-status/0/PAID", "/admin/orders/to-next-handle-status/0"}) {
            mvc.perform(post(route).with(csrf()).with(user(adminDetails))).andExpect(status().isNotFound());
        }
    }

    @Test
    void orderDetailHidesCancelledAndMomoActionsAndEscapesCustomerText() throws Exception {
        var controller = new com.group4.ecommerceplatform.controllers.admin.OrderController();
        var service = mock(com.group4.ecommerceplatform.services.admin.OrderService.class);
        var transactions = mock(TransactionHistoryRepository.class);
        ReflectionTestUtils.setField(controller, "orderService", service);
        ReflectionTestUtils.setField(controller, "transactionHistoryRepository", transactions);
        var resolver = new org.thymeleaf.spring6.view.ThymeleafViewResolver();
        resolver.setTemplateEngine(webContext.getBean(org.thymeleaf.spring6.SpringTemplateEngine.class));
        resolver.setCharacterEncoding("UTF-8");
        var renderedMvc = MockMvcBuilders.standaloneSetup(controller).setViewResolvers(resolver).build();
        Order order = new Order(); order.setId(42); order.setOrderCode("TEST-42"); order.setCreatedAt(LocalDateTime.now());
        order.setNote("<script>alert(1)</script>");
        when(service.getOrderById(42)).thenReturn(order);
        when(transactions.findByOrderIdOrderByCreatedAtDesc(42)).thenReturn(List.of());
        for (String method : List.of("COD", "MOMO")) {
            order.setPaymentMethod(method);
            for (String state : List.of("ACTIVE", "PAYMENT_CANCELLED", "SHIPPING_CANCELLED")) {
                order.setPaymentStatus(state.equals("PAYMENT_CANCELLED") ? "CANCELLED" : "PENDING");
                order.setShippingStatus(state.equals("SHIPPING_CANCELLED") ? "CANCELLED" : "PENDING");
                String html = renderedMvc.perform(get("/admin/orders/detail/42")).andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                assertEquals(state.equals("ACTIVE") && method.equals("COD"), html.contains("action=\"/admin/orders/to-next-handle-status/42\""));
                assertEquals(state.equals("ACTIVE") && method.equals("COD"), html.contains("action=\"/admin/orders/change-status/42/PAID\""));
                assertFalse(html.contains(order.getNote()));
                assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
            }
        }
    }

    @Test
    void paginationKeepsSizeAndKeywordAndClampsEmptyAndExtremePages() throws Exception {
        for (String route : new String[]{"/admin/products", "/admin/users", "/admin/orders"}) {
            mvc.perform(get(route).param("page", "2147483647").param("size", "5")
                            .param("keyword", "__phase5_no_match__").with(user(adminDetails)))
                    .andExpect(status().isOk()).andExpect(model().attribute("currentPage", 1))
                    .andExpect(model().attribute("size", 5)).andExpect(model().attribute("keyword", "__phase5_no_match__"))
                    .andExpect(content().string(containsString("name=\"size\" value=\"5\"")));
            var result = mvc.perform(get(route).param("size", "1").with(user(adminDetails)))
                    .andExpect(status().isOk()).andReturn();
            if ((Integer) result.getModelAndView().getModel().get("totalPages") > 1) {
                assertTrue(result.getResponse().getContentAsString().contains("size=1"));
            }
        }
    }

    @Test
    void adminOrderDetailRendersOrderInfoAndReturns404ForInvalidIds() throws Exception {
        Order sampleOrder = orderRepository.findAll().getFirst();

        mvc.perform(get("/admin/orders/detail/" + sampleOrder.getId()).with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/pages/order-detail"))
                .andExpect(content().string(containsString(sampleOrder.getOrderCode())));

        mvc.perform(get("/admin/orders/detail/999999").with(user(adminDetails)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/admin/orders/detail/0").with(user(adminDetails)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminPostEndpointsRequireCsrf() throws Exception {
        mvc.perform(post("/admin/brands").with(user(adminDetails)).param("name", "TestBrand"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/coupons").with(user(adminDetails)).param("code", "TEST10"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/toggle/2").with(user(adminDetails)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/products/toggle/1").with(user(adminDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPaginationClampsInvalidPagesSafely() throws Exception {
        mvc.perform(get("/admin/products").param("page", "0").param("size", "5").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 1));

        mvc.perform(get("/admin/orders").param("page", "9999").with(user(adminDetails)))
                .andExpect(status().isOk());

        mvc.perform(get("/admin/users").param("page", "-2").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 1));
    }

    @Test
    void brandServiceBlocksDuplicateAndDeletingBrandInUse() {
        BrandServiceImpl service = new BrandServiceImpl();
        BrandRepository brandRepo = mock(BrandRepository.class);
        ProductRepository productRepo = mock(ProductRepository.class);
        ReflectionTestUtils.setField(service, "brandRepository", brandRepo);
        ReflectionTestUtils.setField(service, "productRepository", productRepo);

        Brand existing = new Brand("Intel", "intel");
        existing.setId(1);
        when(brandRepo.findByNameIgnoreCase("Intel")).thenReturn(Optional.of(existing));
        assertThrows(IllegalArgumentException.class, () -> service.saveBrand(new Brand("Intel", "")));

        when(brandRepo.findById(1)).thenReturn(Optional.of(existing));
        when(productRepo.countByBrandId(1)).thenReturn(4L);
        assertThrows(IllegalStateException.class, () -> service.deleteBrand(1));
        verify(brandRepo, never()).delete(any());
    }

    @Test
    void categoryServiceBlocksDeletingCategoryInUse() {
        CategoryServiceImpl service = new CategoryServiceImpl();
        CategoryRepository catRepo = mock(CategoryRepository.class);
        ProductRepository productRepo = mock(ProductRepository.class);
        ReflectionTestUtils.setField(service, "categoryRepository", catRepo);
        ReflectionTestUtils.setField(service, "productRepository", productRepo);

        Category cpu = new Category("CPU");
        cpu.setId(1);
        when(catRepo.findById(1)).thenReturn(Optional.of(cpu));
        when(productRepo.countByCategoryId(1)).thenReturn(4L);
        assertThrows(IllegalStateException.class, () -> service.deleteCategory(1));
        verify(catRepo, never()).delete(any());
    }

    @Test
    void userServicePreventsAdminSelfLockAndTogglesOtherUsers() {
        UserServiceImpl service = new UserServiceImpl();
        UserRepository repo = mock(UserRepository.class);
        ReflectionTestUtils.setField(service, "userRepository", repo);

        assertThrows(IllegalStateException.class, () -> service.toggleUserActive(1, 1));
        verifyNoInteractions(repo);

        User target = new User();
        target.setId(2);
        target.setIsActive(true);
        when(repo.findByIdForUpdate(2)).thenReturn(Optional.of(target));
        service.toggleUserActive(2, 1);
        assertFalse(target.getIsActive());
        verify(repo).save(target);
    }

    @Test
    void couponServiceValidatesPercentAndDateRange() {
        CouponServiceImpl service = new CouponServiceImpl();
        CouponRepository repo = mock(CouponRepository.class);
        ReflectionTestUtils.setField(service, "couponRepository", repo);

        Coupon badPercent = new Coupon();
        badPercent.setCode("OVER100");
        badPercent.setDiscountType("PERCENT");
        badPercent.setDiscountValue(new BigDecimal("150"));
        badPercent.setStartDate(LocalDateTime.now());
        badPercent.setEndDate(LocalDateTime.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.saveCoupon(badPercent));

        Coupon badDates = new Coupon();
        badDates.setCode("BADDATE");
        badDates.setDiscountType("FIXED");
        badDates.setDiscountValue(new BigDecimal("50000"));
        LocalDateTime now = LocalDateTime.now();
        badDates.setStartDate(now);
        badDates.setEndDate(now.minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.saveCoupon(badDates));
    }

    @Test
    void adminOrderServiceRejectsMutationsOnCancelledOrders() {
        OrderServiceImpl service = new OrderServiceImpl();
        OrderRepository repo = mock(OrderRepository.class);
        ReflectionTestUtils.setField(service, "orderRepository", repo);

        Order cancelled = new Order();
        cancelled.setId(10);
        cancelled.setPaymentMethod("COD");
        cancelled.setPaymentStatus("CANCELLED");
        cancelled.setShippingStatus("CANCELLED");

        when(repo.findByIdForUpdate(10)).thenReturn(Optional.of(cancelled));
        when(repo.findByIdAndPaymentMethod(10, "COD")).thenReturn(Optional.of(cancelled));

        assertThrows(IllegalStateException.class, () -> service.changeToNextHandleStatus(10));
        assertThrows(IllegalStateException.class, () -> service.changeCodePaymentStatus(10, "PAID"));
        verify(repo, never()).save(any());
    }

    @Test
    void productServiceDeduplicatesSpecsAndImagesWhenSavingWithDetails() {
        ProductServiceImpl service = new ProductServiceImpl();
        CategoryRepository catRepo = mock(CategoryRepository.class);
        BrandRepository brandRepo = mock(BrandRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        ProductSpecificationRepository specRepo = mock(ProductSpecificationRepository.class);
        ProductImageRepository imgRepo = mock(ProductImageRepository.class);

        ReflectionTestUtils.setField(service, "categoryRepository", catRepo);
        ReflectionTestUtils.setField(service, "brandRepository", brandRepo);
        ReflectionTestUtils.setField(service, "productRepository", prodRepo);
        ReflectionTestUtils.setField(service, "specificationRepository", specRepo);
        ReflectionTestUtils.setField(service, "imageRepository", imgRepo);

        Category cat = new Category("CPU");
        cat.setId(1);
        cat.setCode("CPU");
        Brand brand = new Brand("AMD", "amd");
        brand.setId(2);

        Product p = new Product();
        p.setName("AMD Ryzen 9 9950X");
        p.setSku("CPU-AMD-9950X");
        p.setCategory(cat);
        p.setBrand(brand);
        p.setPrice(new BigDecimal("17990000"));
        p.setStockQuantity(5);
        p.setThumbnailUrl("https://example.invalid/main.jpg");

        when(catRepo.findById(1)).thenReturn(Optional.of(cat));
        when(brandRepo.findById(2)).thenReturn(Optional.of(brand));
        when(prodRepo.findBySku("CPU-AMD-9950X")).thenReturn(Optional.empty());
        when(prodRepo.findBySlug(any())).thenReturn(Optional.empty());
        when(prodRepo.save(any(Product.class))).thenAnswer(inv -> {
            Product saved = inv.getArgument(0);
            saved.setId(99);
            return saved;
        });

        service.saveProductWithDetails(
                p,
                List.of("socket", "SOCKET", "tdp_watt", ""),
                List.of("Socket", "Socket dup", "TDP", "Empty"),
                List.of("AM5", "LGA1700", "170", ""),
                List.of("", "", "W", ""),
                List.of("Tương thích", "Tương thích", "Tương thích", ""),
                List.of("https://example.invalid/main.jpg", "https://example.invalid/side.jpg", "https://example.invalid/side.jpg")
        );

        @SuppressWarnings("unchecked")
        var specCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(specRepo).saveAll(specCaptor.capture());
        assertEquals(2, specCaptor.getValue().size());

        @SuppressWarnings("unchecked")
        var imgCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(imgRepo).saveAll(imgCaptor.capture());
        assertEquals(2, imgCaptor.getValue().size());
    }
}
