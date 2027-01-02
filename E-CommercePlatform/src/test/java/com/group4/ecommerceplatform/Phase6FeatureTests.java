package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.dto.CouponApplyResultDto;
import com.group4.ecommerceplatform.dto.PcBuildSaveRequestDto;
import com.group4.ecommerceplatform.dto.PcBuildSelectionItemDto;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import com.group4.ecommerceplatform.services.client.PcCompatibilityService;
import com.group4.ecommerceplatform.services.client.impl.CouponClientServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.OrderServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.PcBuilderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class Phase6FeatureTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PcBuildRepository pcBuildRepository;

    private MockMvc mvc;
    private CustomUserDetails user1;
    private CustomUserDetails user2;
    private User customer1;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        customer1 = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        User customer2 = userRepository.findByEmail("khach2@pcgear.vn").orElseThrow();
        user1 = new CustomUserDetails(customer1);
        user2 = new CustomUserDetails(customer2);
    }

    @Test
    void pcBuilderPageRendersForAnonymousGuest() throws Exception {
        mvc.perform(get("/pc-builder"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Xây Dựng Cấu Hình PC")))
                .andExpect(content().string(containsString("Vi xử lý (CPU)")))
                .andExpect(content().string(containsString("Bo mạch chủ (Mainboard)")));
    }

    @Test
    void compatibilityApiChecksValidAm5BuildAndEnforcesCsrf() throws Exception {
        Product cpu = productRepository.findBySku("CPU-AMD-7600").orElseThrow();
        Product mb = productRepository.findBySku("MB-GIG-B650MA").orElseThrow();
        Product ram = productRepository.findBySku("RAM-GSK-32D5N").orElseThrow();
        Product gpu = productRepository.findBySku("GPU-MSI-4070SV").orElseThrow();
        Product psu = productRepository.findBySku("PSU-COR-RM750E").orElseThrow();
        Product pcCase = productRepository.findBySku("CASE-NZX-H5F").orElseThrow();
        Product cooler = productRepository.findBySku("CLR-TR-PA120SE").orElseThrow();

        String json = """
                {
                  "items": [
                    {"slotType": "CPU", "productId": %d, "quantity": 1},
                    {"slotType": "MAINBOARD", "productId": %d, "quantity": 1},
                    {"slotType": "RAM", "productId": %d, "quantity": 1},
                    {"slotType": "GPU", "productId": %d, "quantity": 1},
                    {"slotType": "PSU", "productId": %d, "quantity": 1},
                    {"slotType": "CASE", "productId": %d, "quantity": 1},
                    {"slotType": "COOLER", "productId": %d, "quantity": 1}
                  ]
                }
                """.formatted(cpu.getId(), mb.getId(), ram.getId(), gpu.getId(), psu.getId(), pcCase.getId(), cooler.getId());

        // Missing CSRF -> 403
        mvc.perform(post("/pc-builder/check-compatibility")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        // Valid CSRF -> compatible build
        mvc.perform(post("/pc-builder/check-compatibility")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compatible").value(true))
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.estimatedWattage").value(385))
                .andExpect(jsonPath("$.recommendedPsuWattage").value(650))
                .andExpect(jsonPath("$.items", hasSize(7)));
    }

    @Test
    void compatibilityApiDetectsSocketRamFormFactorGpuLengthAndPsuIssues() throws Exception {
        Product intelCpu = productRepository.findBySku("CPU-INT-13400F").orElseThrow(); // LGA1700
        Product am5AtxMb = productRepository.findBySku("MB-ASU-B650EF").orElseThrow();  // AM5, DDR5, ATX
        Product ddr4Ram = productRepository.findBySku("RAM-KIN-16D4").orElseThrow();    // DDR4
        Product bigGpu = productRepository.findBySku("GPU-GIG-4080SG").orElseThrow();   // 342mm, rec 850W
        Product matxCase = productRepository.findBySku("CASE-DC-CH370").orElseThrow();  // mATX/ITX, max GPU 320mm
        Product smallPsu = productRepository.findBySku("PSU-CM-650B").orElseThrow();    // 650W (< 850W rec)

        String json = """
                {
                  "items": [
                    {"slotType": "CPU", "productId": %d, "quantity": 1},
                    {"slotType": "MAINBOARD", "productId": %d, "quantity": 1},
                    {"slotType": "RAM", "productId": %d, "quantity": 1},
                    {"slotType": "GPU", "productId": %d, "quantity": 1},
                    {"slotType": "CASE", "productId": %d, "quantity": 1},
                    {"slotType": "PSU", "productId": %d, "quantity": 1}
                  ]
                }
                """.formatted(intelCpu.getId(), am5AtxMb.getId(), ddr4Ram.getId(),
                bigGpu.getId(), matxCase.getId(), smallPsu.getId());

        mvc.perform(post("/pc-builder/check-compatibility")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compatible").value(false))
                .andExpect(jsonPath("$.errors[*].code", hasItems(
                        "SOCKET_MISMATCH",
                        "RAM_MAINBOARD_MISMATCH",
                        "FORM_FACTOR_MISMATCH",
                        "GPU_LENGTH_EXCEEDED"
                )))
                .andExpect(jsonPath("$.warnings[*].code", hasItem("PSU_BELOW_RECOMMENDED")));
    }

    @Test
    void pcBuilderAuthAndIdorProtectionEnforced() throws Exception {
        PcBuild seededBuild = pcBuildRepository.findByUserIdOrderByUpdatedAtDesc(customer1.getId()).getFirst();

        // Guest redirected from /pc-builder/my-builds
        mvc.perform(get("/pc-builder/my-builds"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        // Guest gets 401 JSON for save and add-to-cart
        mvc.perform(post("/pc-builder/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"items\":[]}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/pc-builder/add-to-cart")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isUnauthorized());

        // Owner sees seeded build
        mvc.perform(get("/pc-builder/my-builds").with(user(user1)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PC Gaming 2K RTX 4070 Super")));

        // Owner can load build into PC Builder
        mvc.perform(get("/pc-builder").param("buildId", seededBuild.getId().toString()).with(user(user1)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PC Gaming 2K RTX 4070 Super")));

        // Another user cannot view or delete user1's build (404 IDOR protection)
        mvc.perform(get("/pc-builder").param("buildId", seededBuild.getId().toString()).with(user(user2)))
                .andExpect(status().isNotFound());

        mvc.perform(post("/pc-builder/delete/" + seededBuild.getId()).with(user(user2)).with(csrf()))
                .andExpect(status().isNotFound());

        // Missing CSRF on save -> 403
        mvc.perform(post("/pc-builder/save")
                        .with(user(user1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"items\":[]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void checkoutApplyCouponEndpointRequiresAuthAndCsrf() throws Exception {
        mvc.perform(post("/cart/checkout/apply-coupon")
                        .with(csrf())
                        .param("couponCode", "PCGEAR10"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/cart/checkout/apply-coupon")
                        .with(user(user1))
                        .param("couponCode", "PCGEAR10"))
                .andExpect(status().isForbidden());
    }

    @Test
    void builderProtectedRoutesRejectGuestsMissingCsrfAndOtherOwners() throws Exception {
        PcBuild build = pcBuildRepository.findByUserIdOrderByUpdatedAtDesc(customer1.getId()).getFirst();
        for (String path : List.of("/pc-builder/my-builds", "/pc-builder/delete/" + build.getId(),
                "/pc-builder/my-builds/" + build.getId() + "/add-to-cart")) {
            if (path.equals("/pc-builder/my-builds")) {
                mvc.perform(get(path)).andExpect(status().is3xxRedirection());
            } else {
                mvc.perform(post(path).with(csrf())).andExpect(status().is3xxRedirection());
                mvc.perform(post(path).with(user(user1))).andExpect(status().isForbidden());
            }
        }
        mvc.perform(post("/pc-builder/my-builds/" + build.getId() + "/add-to-cart")
                        .with(user(user2)).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/pc-builder/save").with(user(user2)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buildId\":" + build.getId() + ",\"name\":\"Intruder\",\"items\":[{\"slotType\":\"CPU\",\"productId\":"
                                + productRepository.findBySku("CPU-AMD-7600").orElseThrow().getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/pc-builder/add-to-cart").with(user(user1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isForbidden());
        for (String payload : List.of("{\"items\":[null]}", "{\"items\":\"bad\"}", "[]")) {
            mvc.perform(post("/pc-builder/check-compatibility").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest());
        }
        for (String payload : List.of("{}", "{\"message\":42}", "{\"message\":{}}", "[]")) {
            mvc.perform(post("/chat").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void aiChatbotHandlesOfflinePcBuilderAndComponentQueries() throws Exception {
        mvc.perform(post("/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tư vấn build pc tương thích\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("chưa được kích hoạt")))
                .andExpect(content().string(containsString("/pc-builder")));

        mvc.perform(post("/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tìm CPU dưới 6 triệu\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("chưa được kích hoạt")))
                .andExpect(content().string(containsString("/products/")));

        mvc.perform(post("/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void couponClientServiceValidatesCapsAndManagesUsageUnderLock() {
        CouponRepository couponRepo = mock(CouponRepository.class);
        CouponClientServiceImpl service = new CouponClientServiceImpl();
        ReflectionTestUtils.setField(service, "couponRepository", couponRepo);

        Coupon percentCoupon = new Coupon();
        percentCoupon.setId(1);
        percentCoupon.setCode("PCGEAR10");
        percentCoupon.setDiscountType("PERCENT");
        percentCoupon.setDiscountValue(new BigDecimal("10.00"));
        percentCoupon.setMinOrderAmount(new BigDecimal("3000000.00"));
        percentCoupon.setMaxDiscountAmount(new BigDecimal("500000.00"));
        percentCoupon.setUsageLimit(10);
        percentCoupon.setUsedCount(2);
        percentCoupon.setStartDate(LocalDateTime.now().minusDays(1));
        percentCoupon.setEndDate(LocalDateTime.now().plusDays(10));
        percentCoupon.setIsActive(true);

        when(couponRepo.findByCodeIgnoreCase("PCGEAR10")).thenReturn(Optional.of(percentCoupon));
        when(couponRepo.findByCodeIgnoreCaseForUpdate("PCGEAR10")).thenReturn(Optional.of(percentCoupon));
        when(couponRepo.findByIdForUpdate(1)).thenReturn(Optional.of(percentCoupon));
        when(couponRepo.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

        // 10% of 10,000,000 = 1,000,000 -> capped at maxDiscountAmount 500,000
        CouponApplyResultDto preview = service.previewCoupon(" pcgear10 ", new BigDecimal("10000000.00"));
        assertTrue(preview.isValid());
        assertEquals(new BigDecimal("500000.00"), preview.getDiscountAmount());
        assertEquals(new BigDecimal("9500000.00"), preview.getFinalPrice());

        // Below minimum order -> invalid
        CouponApplyResultDto tooLow = service.previewCoupon("PCGEAR10", new BigDecimal("2000000.00"));
        assertFalse(tooLow.isValid());

        // Consume under pessimistic lock increments usedCount
        CouponClientService.ConsumedCoupon consumed =
                service.consumeCouponForOrder("PCGEAR10", new BigDecimal("4000000.00"));
        assertEquals(new BigDecimal("400000.00"), consumed.discountAmount());
        assertEquals(new BigDecimal("3600000.00"), consumed.finalPrice());
        assertEquals(3, percentCoupon.getUsedCount());

        // Release decrements usedCount
        service.releaseCouponUsage(1);
        assertEquals(2, percentCoupon.getUsedCount());

        // Exhausted coupon rejected
        percentCoupon.setUsedCount(10);
        assertThrows(IllegalArgumentException.class,
                () -> service.consumeCouponForOrder("PCGEAR10", new BigDecimal("5000000.00")));

        // Expired coupon rejected
        percentCoupon.setUsedCount(1);
        percentCoupon.setEndDate(LocalDateTime.now().minusMinutes(1));
        assertFalse(service.previewCoupon("PCGEAR10", new BigDecimal("5000000.00")).isValid());
    }

    @Test
    void orderServiceAppliesCouponAndReleasesOnCancel() {
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderDetailRepository detailRepo = mock(OrderDetailRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        CouponClientService couponClientService = mock(CouponClientService.class);

        OrderServiceImpl orderService = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderService, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderService, "orderDetailRepository", detailRepo);
        ReflectionTestUtils.setField(orderService, "userRepository", userRepo);
        ReflectionTestUtils.setField(orderService, "productRepository", prodRepo);
        ReflectionTestUtils.setField(orderService, "couponClientService", couponClientService);

        User u = new User();
        u.setId(1);
        u.setFullName("Khach Test");

        Product p = new Product();
        p.setId(10);
        p.setName("CPU Test");
        p.setPrice(new BigDecimal("5000000.00"));
        p.setStockQuantity(5);
        p.setIsActive(true);

        CartProduct cp = new CartProduct();
        cp.setProductId(10);
        cp.setProduct(p);
        cp.setQuantity(1);

        Coupon coupon = new Coupon();
        coupon.setId(7);
        coupon.setCode("PCGEAR10");

        when(prodRepo.findByIdForUpdate(10)).thenReturn(Optional.of(p));
        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(99);
            return o;
        });
        when(couponClientService.consumeCouponForOrder("PCGEAR10", new BigDecimal("5000000.00")))
                .thenReturn(new CouponClientService.ConsumedCoupon(
                        coupon, new BigDecimal("500000.00"), new BigDecimal("4500000.00")));

        Order created = orderService.createOrderFromCart(
                u, "PCG-COUPON-1", List.of(cp), new BigDecimal("5000000.00"),
                "COD", "123 Le Loi, Quan 1, TP.HCM", "0901234567", "Note", "PCGEAR10");

        assertEquals(coupon, created.getCoupon());
        assertEquals(new BigDecimal("5000000.00"), created.getSubtotalPrice());
        assertEquals(new BigDecimal("500000.00"), created.getDiscountAmount());
        assertEquals(new BigDecimal("4500000.00"), created.getFinalPrice());
        assertEquals(4, p.getStockQuantity());

        when(orderRepo.findByIdForUpdate(99)).thenReturn(Optional.of(created));
        orderService.cancelOrder(99);
        assertEquals(5, p.getStockQuantity());
        verify(couponClientService, times(1)).releaseCouponUsage(7);

        ReflectionTestUtils.setField(orderService,"bank",new com.group4.ecommerceplatform.bank.BankConfig("999999","000000","QA","QA"));
        // Reject a zero-value bank transfer
        when(couponClientService.consumeCouponForOrder("FREE100", new BigDecimal("5000000.00")))
                .thenReturn(new CouponClientService.ConsumedCoupon(
                        coupon, new BigDecimal("5000000.00"), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrderFromCart(
                u, "PCG-COUPON-ZERO", List.of(cp), new BigDecimal("5000000.00"),
                "BANK_TRANSFER", "123 Le Loi, Quan 1, TP.HCM", "0901234567", "Note", "FREE100"));
    }

    @Test
    void pcBuilderServiceUnitValidatesSlotsOwnershipAndAddToCart() {
        ProductRepository prodRepo = mock(ProductRepository.class);
        PcBuildRepository buildRepo = mock(PcBuildRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        PcCompatibilityService compatService = mock(PcCompatibilityService.class);
        CartService cartService = mock(CartService.class);

        PcBuilderServiceImpl service = new PcBuilderServiceImpl();
        ReflectionTestUtils.setField(service, "productRepository", prodRepo);
        ReflectionTestUtils.setField(service, "pcBuildRepository", buildRepo);
        ReflectionTestUtils.setField(service, "userRepository", userRepo);
        ReflectionTestUtils.setField(service, "pcCompatibilityService", compatService);
        ReflectionTestUtils.setField(service, "cartService", cartService);

        Category cpuCat = new Category();
        cpuCat.setCode("CPU");
        Category gpuCat = new Category();
        gpuCat.setCode("GPU");

        Product cpu = new Product();
        cpu.setId(1);
        cpu.setName("Intel i5");
        cpu.setCategory(cpuCat);
        cpu.setPrice(new BigDecimal("4890000.00"));
        cpu.setStockQuantity(10);
        cpu.setIsActive(true);

        Product gpu = new Product();
        gpu.setId(2);
        gpu.setName("RTX 4060");
        gpu.setCategory(gpuCat);
        gpu.setPrice(new BigDecimal("8190000.00"));
        gpu.setStockQuantity(10);
        gpu.setIsActive(true);

        when(prodRepo.findById(1)).thenReturn(Optional.of(cpu));
        when(prodRepo.findById(2)).thenReturn(Optional.of(gpu));

        // Slot-category mismatch rejected (GPU in CPU slot)
        assertThrows(IllegalArgumentException.class, () -> service.evaluateSelection(
                List.of(new PcBuildSelectionItemDto("CPU", 2, 1))));

        // Quantity > 1 rejected on single-slot CPU
        assertThrows(IllegalArgumentException.class, () -> service.evaluateSelection(
                List.of(new PcBuildSelectionItemDto("CPU", 1, 2))));

        // Updating another user's build throws NotFoundException
        PcBuildSaveRequestDto updateReq = new PcBuildSaveRequestDto();
        updateReq.setBuildId(55);
        updateReq.setName("Hacked Build");
        updateReq.setItems(List.of(new PcBuildSelectionItemDto("CPU", 1, 1)));
        when(compatService.checkCompatibility(any())).thenReturn(new CompatibilityResultDto());
        when(buildRepo.findByIdAndUserId(55, 2)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.saveBuild(2, updateReq));

        // Add selection to cart invokes cartService for each item
        int added = service.addSelectionToCart(1, List.of(
                new PcBuildSelectionItemDto("CPU", 1, 1),
                new PcBuildSelectionItemDto("GPU", 2, 1)));
        assertEquals(2, added);
        verify(cartService).addProductToCart(1, 1, 1);
        verify(cartService).addProductToCart(1, 2, 1);
    }
}
