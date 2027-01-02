package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.controllers.admin.*;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.admin.BrandService;
import com.group4.ecommerceplatform.services.admin.CouponService;
import com.group4.ecommerceplatform.services.admin.ProductService;
import com.group4.ecommerceplatform.services.admin.impl.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** All mutations use mock repositories; these tests never write to a database. */
class Phase5AdminRegressionTests {
    private ProductServiceImpl service;
    private ProductRepository products;
    private ProductSpecificationRepository specs;
    private ProductImageRepository images;
    private Product existing;

    @BeforeEach
    void setUp() {
        service = new ProductServiceImpl();
        products = mock(ProductRepository.class);
        specs = mock(ProductSpecificationRepository.class);
        images = mock(ProductImageRepository.class);
        var categories = mock(CategoryRepository.class);
        var brands = mock(BrandRepository.class);
        ReflectionTestUtils.setField(service, "productRepository", products);
        ReflectionTestUtils.setField(service, "specificationRepository", specs);
        ReflectionTestUtils.setField(service, "imageRepository", images);
        ReflectionTestUtils.setField(service, "categoryRepository", categories);
        ReflectionTestUtils.setField(service, "brandRepository", brands);
        existing = product();
        when(categories.findById(1)).thenReturn(Optional.of(existing.getCategory()));
        when(brands.findById(1)).thenReturn(Optional.of(existing.getBrand()));
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(existing));
        when(products.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Product product() {
        Product p = new Product();
        p.setId(1); p.setName("Test CPU"); p.setSku("CPU-TEST"); p.setPrice(new BigDecimal("100"));
        Category c = new Category("CPU"); c.setId(1); c.setCode("CPU"); p.setCategory(c);
        Brand b = new Brand("AMD", "amd"); b.setId(1); p.setBrand(b);
        return p;
    }

    private Coupon coupon() {
        Coupon c = new Coupon();
        c.setCode("TEST10"); c.setDiscountType("PERCENT"); c.setDiscountValue(BigDecimal.TEN);
        c.setStartDate(LocalDateTime.of(2026, 1, 1, 0, 0)); c.setEndDate(c.getStartDate().plusDays(1));
        return c;
    }

    @Test
    void omittedDetailsPreserveCollectionsButExplicitEmptyDetailsClearThem() {
        service.saveProductWithDetails(product(), null, null, null, null, null, null);
        verifyNoInteractions(specs, images);
        Product clearing = product(); clearing.setThumbnailUrl("https://example.invalid/keep-thumbnail.jpg");
        service.saveProductWithDetails(clearing, List.of(""), null, null, null, null, List.of(""));
        assertEquals(clearing.getThumbnailUrl(), existing.getThumbnailUrl());
        verify(specs).deleteByProductId(1); verify(specs).flush(); verify(specs, never()).saveAll(any());
        verify(images).deleteByProductId(1); verify(images).flush(); verify(images, never()).saveAll(any());
    }

    @Test
    void keysAreDeduplicatedAfterColumnLengthNormalization() {
        service.saveProductWithDetails(product(), List.of("x".repeat(100) + "a", "x".repeat(100) + "b"),
                List.of("A", "B"), List.of("1", "2"), null, null, null);
        @SuppressWarnings("unchecked") ArgumentCaptor<List<ProductSpecification>> capture = ArgumentCaptor.forClass(List.class);
        verify(specs).saveAll(capture.capture());
        assertEquals(1, capture.getValue().size()); assertEquals(100, capture.getValue().getFirst().getSpecKey().length());
    }

    @Test
    void rejectsUnsafeImageSchemesBeforePersistingAnything() {
        for (String url : List.of("javascript:alert(1)", "data:image/svg+xml,test", "//evil.test/x", "/\\evil.test/x", "https://x.test/\nimage")) {
            Product p = product(); p.setThumbnailUrl(url);
            assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p), url);
            assertThrows(IllegalArgumentException.class, () -> service.saveProductWithDetails(product(), null, null, null, null, null, List.of(url)), url);
            BrandServiceImpl brandService = new BrandServiceImpl();
            Brand b = new Brand("AMD", "amd"); b.setLogoUrl(url);
            assertThrows(IllegalArgumentException.class, () -> brandService.saveBrand(b), url);
        }
        verifyNoInteractions(products, images, specs);
    }

    @Test
    void acceptsHttpsAndLocalImagePaths() {
        for (String url : List.of("https://example.invalid/image.jpg?a=1&b=2", "/images/cpu.png")) {
            Product p = product(); p.setThumbnailUrl(url);
            service.saveProduct(p); assertEquals(url, existing.getThumbnailUrl());
        }
    }

    @Test
    void productLengthMoneyAndDuplicateValidationPreventsSave() {
        Product p = product(); p.setSku("X".repeat(101));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        p.setSku("OK"); p.setShortSpecs("x".repeat(501));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        p.setShortSpecs(null); p.setOriginalPrice(new BigDecimal("99"));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        p.setOriginalPrice(new BigDecimal("10000000000000000"));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        p.setOriginalPrice(null); p.setPrice(new BigDecimal("100.001"));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        p.setPrice(BigDecimal.TEN);
        Product duplicate = product(); duplicate.setId(2);
        when(products.findBySku("OK")).thenReturn(Optional.of(duplicate));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        when(products.findBySku("OK")).thenReturn(Optional.empty());
        p.setSlug("duplicate"); when(products.findBySlug("duplicate")).thenReturn(Optional.of(duplicate));
        assertThrows(IllegalArgumentException.class, () -> service.saveProduct(p));
        verify(products, never()).save(any());
    }

    @Test
    void generatedSlugSuffixFitsColumnWhenNameHas255Characters() {
        Product p = product(); p.setId(null); p.setName("x".repeat(255));
        when(products.findBySlug("x".repeat(255))).thenReturn(Optional.of(existing));
        service.saveProduct(p); assertTrue(p.getSlug().length() <= 255);
    }

    @Test
    void categoryAndBrandRejectOversizedFields() {
        CategoryServiceImpl c = new CategoryServiceImpl();
        Category category = new Category("x".repeat(256));
        assertThrows(IllegalArgumentException.class, () -> c.saveCategory(category));
        category.setName("CPU"); category.setDescription("x".repeat(501));
        assertThrows(IllegalArgumentException.class, () -> c.saveCategory(category));
        assertThrows(IllegalArgumentException.class, () -> c.updateCategory(category));
        BrandServiceImpl b = new BrandServiceImpl();
        assertThrows(IllegalArgumentException.class, () -> b.saveBrand(new Brand("x".repeat(151), "slug")));
    }

    @Test
    void couponRejectsBoundaryViolationsAndDuplicatesAndOwnsUsedCount() {
        CouponServiceImpl s = new CouponServiceImpl(); var repo = mock(CouponRepository.class);
        ReflectionTestUtils.setField(s, "couponRepository", repo);
        Coupon c = coupon(); c.setDescription("x".repeat(256));
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setDescription(null); c.setMaxDiscountAmount(new BigDecimal("-1"));
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setMaxDiscountAmount(new BigDecimal("10000000000000000"));
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setMaxDiscountAmount(BigDecimal.ONE); c.setUsageLimit(0);
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setUsageLimit(1); c.setEndDate(c.getStartDate());
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setEndDate(c.getStartDate().plusDays(1)); c.setDiscountValue(new BigDecimal("100.01"));
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        c.setDiscountValue(BigDecimal.TEN);
        when(repo.findByCodeIgnoreCase("TEST10")).thenReturn(Optional.of(coupon()));
        assertThrows(IllegalArgumentException.class, () -> s.saveCoupon(c));
        when(repo.findByCodeIgnoreCase("TEST10")).thenReturn(Optional.empty());
        c.setUsedCount(99); s.saveCoupon(c); assertEquals(0, c.getUsedCount());
        Coupon stored = coupon(); stored.setId(1); stored.setUsedCount(7);
        c.setId(1); when(repo.findById(1)).thenReturn(Optional.of(stored));
        s.saveCoupon(c); assertEquals(7, stored.getUsedCount());
    }

    @Test
    void momoAndCancelledOrdersCannotChangeCodAndMissingOrdersAreNotFound() {
        OrderServiceImpl s = new OrderServiceImpl(); var repo = mock(OrderRepository.class);
        ReflectionTestUtils.setField(s, "orderRepository", repo);
        Order o = new Order(); o.setPaymentMethod("MOMO"); o.setShippingStatus("PENDING"); o.setPaymentStatus("PAID");
        when(repo.findByIdForUpdate(1)).thenReturn(Optional.of(o));
        assertThrows(IllegalArgumentException.class, () -> s.changeCodePaymentStatus(1, "UNPAID"));
        o.setPaymentStatus("PENDING");
        assertThrows(IllegalStateException.class, () -> s.changeToNextHandleStatus(1));
        assertEquals("PENDING", o.getShippingStatus());
        for (boolean paymentCancelled : List.of(true, false)) {
            o.setPaymentMethod("COD"); o.setPaymentStatus(paymentCancelled ? "CANCELLED" : "UNPAID");
            o.setShippingStatus(paymentCancelled ? "PENDING" : "CANCELLED");
            assertThrows(IllegalStateException.class, () -> s.changeCodePaymentStatus(1, "PAID"));
            assertThrows(IllegalStateException.class, () -> s.changeToNextHandleStatus(1));
        }
        assertThrows(NotFoundException.class, () -> s.changeCodePaymentStatus(999, "PAID"));
        assertThrows(NotFoundException.class, () -> s.changeToNextHandleStatus(999));
        verify(repo, never()).save(any());
    }

    @Test
    void actualMvcBindingSuppressesIdsCountersAndNestedAssociations() throws Exception {
        CouponController coupons = new CouponController(); CouponService couponService = mock(CouponService.class);
        ReflectionTestUtils.setField(coupons, "couponService", couponService);
        var mvc = MockMvcBuilders.standaloneSetup(coupons).build();
        mvc.perform(post("/admin/coupons").param("id", "42").param("usedCount", "99").param("code", "TEST10"))
                .andExpect(status().is3xxRedirection());
        var cc = ArgumentCaptor.forClass(Coupon.class); verify(couponService).saveCoupon(cc.capture());
        assertNull(cc.getValue().getId()); assertEquals(0, cc.getValue().getUsedCount());
        ProductController controller = new ProductController(); ProductService ps = mock(ProductService.class);
        ReflectionTestUtils.setField(controller, "productService", ps);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(post("/admin/products").param("id", "42").param("category.name", "Injected")
                        .param("brand.isActive", "false").param("createdAt", "2020-01-01T00:00")
                        .param("specKeys", "").param("galleryUrls", ""))
                .andExpect(status().is3xxRedirection());
        var pc = ArgumentCaptor.forClass(Product.class);
        verify(ps).saveProductWithDetails(pc.capture(), any(), isNull(), isNull(), isNull(), isNull(), any());
        assertNull(pc.getValue().getId()); assertNull(pc.getValue().getCategory());
        assertNull(pc.getValue().getBrand()); assertNull(pc.getValue().getCreatedAt());
        BrandController brands = new BrandController(); BrandService bs = mock(BrandService.class);
        ReflectionTestUtils.setField(brands, "brandService", bs);
        MockMvcBuilders.standaloneSetup(brands).build().perform(post("/admin/brands").param("id", "42").param("name", "AMD"))
                .andExpect(status().is3xxRedirection());
        var bc = ArgumentCaptor.forClass(Brand.class); verify(bs).saveBrand(bc.capture()); assertNull(bc.getValue().getId());
    }

    @Test
    void singleSpecRowAndGalleryUrlKeepCommasAndEmptySubmissionIntent() throws Exception {
        ProductController controller = new ProductController(); ProductService ps = mock(ProductService.class);
        ReflectionTestUtils.setField(controller, "productService", ps);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(post("/admin/products/update/1").param("expectedStockQuantity", "0").param("specKeys", "socket", "")
                        .param("specNames", "Socket, CPU").param("specValues", "AM4, AM5")
                        .param("galleryUrls", "https://example.invalid/img?w=100,200", ""))
                .andExpect(status().is3xxRedirection());
        verify(ps).saveProductWithDetails(any(), eq(List.of("socket", "")), eq(List.of("Socket, CPU")),
                eq(List.of("AM4, AM5")), isNull(), isNull(), eq(List.of("https://example.invalid/img?w=100,200", "")));
        reset(ps);
        mvc.perform(post("/admin/products/update/1").param("expectedStockQuantity", "0").param("specKeys", "").param("galleryUrls", ""))
                .andExpect(status().is3xxRedirection());
        verify(ps).saveProductWithDetails(any(), eq(List.of("")), isNull(), isNull(), isNull(), isNull(), eq(List.of("")));
        reset(ps);
        mvc.perform(post("/admin/products/update/1").param("expectedStockQuantity", "0")).andExpect(status().is3xxRedirection());
        verify(ps).saveProductWithDetails(any(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull());
    }

    @Test
    void userToggleIgnoresRolePasswordAndCallerIdsAndFailsClosedWithoutActor() throws Exception {
        var controller = new UserController(); var s = mock(com.group4.ecommerceplatform.services.admin.UserService.class);
        var helper = mock(com.group4.ecommerceplatform.security.CurrentUserHelper.class);
        ReflectionTestUtils.setField(controller, "userService", s);
        ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        when(helper.getCurrentUserId()).thenReturn(1);
        MockMvcBuilders.standaloneSetup(controller).build().perform(post("/admin/users/toggle/2").param("reason","Test lock")
                        .param("role", "ADMIN").param("password", "Injected").param("currentAdminId", "2").param("id", "1"))
                .andExpect(status().is3xxRedirection());
        verify(s).toggleWithReason(2,1,"Test lock"); verifyNoMoreInteractions(s);
        UserServiceImpl real = new UserServiceImpl();
        assertThrows(SecurityException.class, () -> real.toggleUserActive(2, null));
    }
}
