package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.BrandRepository;
import com.group4.ecommerceplatform.repositories.CategoryRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class Phase4StorefrontTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    @Transactional
    void quickAddCountsEachUnitWithoutRedirecting(@Autowired UserRepository users,
            @org.springframework.beans.factory.annotation.Qualifier("clientCartService")
            com.group4.ecommerceplatform.services.client.CartService cart) throws Exception {
        var buyer = new CustomUserDetails(users.findByEmail("khach1@pcgear.vn").orElseThrow());
        String id = productRepository.findBySku("CPU-AMD-7600").orElseThrow().getId().toString();
        int initial = cart.getCartItemCount(buyer.getId());
        for (int n = 1; n <= 2; n++) {
            mvc.perform(post("/cart/add").with(user(buyer)).with(csrf())
                            .param("quick", "true").param("productId", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(initial + n));
        }
    }

    @Test
    @Transactional
    void quickAddRequiresCsrfAndRejectsUnavailableStock(@Autowired UserRepository users) throws Exception {
        var buyer = new CustomUserDetails(users.findByEmail("khach1@pcgear.vn").orElseThrow());
        Product product = productRepository.findBySku("CPU-AMD-7600").orElseThrow();
        String id = product.getId().toString();
        mvc.perform(post("/cart/add").with(user(buyer)).param("quick", "true").param("productId", id))
                .andExpect(status().isForbidden());

        product.setStockQuantity(0);
        productRepository.saveAndFlush(product);
        String listing = mvc.perform(get("/products").param("search", "Ryzen 5 7600"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(listing.matches("(?s).*<form class=\"catalog-cart\"[^>]*>.*?<button[^>]*disabled[^>]*>.*?Hết hàng.*"));
        mvc.perform(post("/cart/add").with(user(buyer)).with(csrf())
                        .param("quick", "true").param("productId", id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("tồn kho")));
    }

    @Test
    void homePageRendersPcGearStorefrontWithDynamicDataAndCsrf() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("client/home"))
                .andExpect(content().string(containsString("class=\"catalog-cart\"")))
                .andExpect(content().string(containsString("/client/js/catalog-cart.js")))
                .andExpect(content().string(containsString("id=\"cart-feedback\"")))
                .andExpect(content().string(containsString("PCGear Store")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("TechStore"))))
                .andExpect(content().string(not(containsString("laptop_mac"))));
    }

    @Test
    void productsSupportsCombinedCategoryBrandPriceSearchAndSortFilters() throws Exception {
        Category cpu = categoryRepository.findByCodeIgnoreCase("CPU").orElseThrow();
        Brand amd = brandRepository.findBySlug("amd").orElseThrow();

        MvcResult result = mvc.perform(get("/products")
                        .param("category", String.valueOf(cpu.getId()))
                        .param("brand", String.valueOf(amd.getId()))
                        .param("minPrice", "4000000")
                        .param("maxPrice", "12000000")
                        .param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(view().name("client/products"))
                .andExpect(content().string(containsString("PCGear Store")))
                .andExpect(content().string(not(containsString("TechStore"))))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<Product> products = (List<Product>) result.getModelAndView().getModel().get("products");
        assertFalse(products.isEmpty());
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            assertEquals(cpu.getId(), p.getCategory().getId());
            assertEquals(amd.getId(), p.getBrand().getId());
            assertTrue(p.getPrice().compareTo(new BigDecimal("4000000")) >= 0);
            assertTrue(p.getPrice().compareTo(new BigDecimal("12000000")) <= 0);
            if (i > 0) {
                assertTrue(products.get(i - 1).getPrice().compareTo(p.getPrice()) <= 0);
            }
        }
    }

    @Test
    void productsHandlesReversedPricesInvalidPageAndKeywordSearchSafely() throws Exception {
        mvc.perform(get("/products")
                        .param("page", "0")
                        .param("minPrice", "15000000")
                        .param("maxPrice", "5000000")
                        .param("search", "RTX")
                        .param("sort", "invalid_sort"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 1))
                .andExpect(model().attribute("sort", "newest"));
    }

    @Test
    void productDetailRendersSpecificationsAndReturns404ForMissingId() throws Exception {
        Product cpu = productRepository.findBySku("CPU-AMD-7800X3D").orElseThrow();

        mvc.perform(get("/products/" + cpu.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("client/product-detail"))
                .andExpect(content().string(containsString("PCGear Store")))
                .andExpect(content().string(containsString("CPU-AMD-7800X3D")))
                .andExpect(content().string(containsString("AM5")))
                .andExpect(content().string(not(containsString("TechStore"))));

        mvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void relatedProductsArePublicInStockAndExcludeViewedSku() throws Exception {
        Product cpu = productRepository.findBySku("CPU-AMD-7800X3D").orElseThrow();
        var model = mvc.perform(get("/products/" + cpu.getId())).andExpect(status().isOk())
                .andReturn().getModelAndView().getModel();
        @SuppressWarnings("unchecked")
        List<Product> related = (List<Product>) model.get("relatedProducts");
        assertFalse(related.isEmpty());
        assertTrue(related.size() <= 4);
        for (Product p:related) {
            assertNotEquals(cpu.getId(),p.getId());
            assertEquals(cpu.getCategory().getId(),p.getCategory().getId());
            assertTrue(p.getIsActive());
            assertTrue(p.getStockQuantity()>0);
        }
    }

    @Test
    void authPagesUsePcGearStoreBranding() throws Exception {
        mvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PCGear Store")))
                .andExpect(content().string(not(containsString("TechStore"))));

        mvc.perform(get("/auth/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PCGear Store")))
                .andExpect(content().string(not(containsString("TechStore"))));
    }

    @Test
    @Transactional(readOnly = true)
    void likeMetacharactersAreLiteralAndCountMatchesContent() {
        List<Product> active = productRepository.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive())).toList();
        for (String keyword : List.of("%", "_", "[", "!", "' OR 1=1 --", "RTX")) {
            List<Integer> expected = active.stream().filter(p -> List.of(
                            p.getName(), p.getSku(), p.getShortSpecs() == null ? "" : p.getShortSpecs(),
                            p.getBrand().getName(), p.getCategory().getName()).stream()
                    .anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))))
                    .map(Product::getId).toList();
            var result = productRepository.filterActiveProducts(null, null, null, null,
                    keyword, "name_asc", PageRequest.of(0, 1000));
            assertEquals(expected.size(), result.getTotalElements(), keyword);
            assertEquals(new HashSet<>(expected), new HashSet<>(result.getContent().stream().map(Product::getId).toList()), keyword);
        }
    }

    @Test
    void outOfRangePagesClampWithoutOffsetOverflowAndRetainPageSize() throws Exception {
        var result = mvc.perform(get("/products").param("page", "2147483647")
                        .param("size", "2").param("search", "RTX").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("size", 2))
                .andExpect(content().string(containsString("size=2")))
                .andExpect(content().string(containsString("search=RTX")))
                .andReturn().getModelAndView().getModel();
        assertEquals(result.get("totalPages"), result.get("currentPage"));
        assertFalse(((List<?>) result.get("products")).isEmpty());

        mvc.perform(get("/products").param("page", "-5").param("size", "0"))
                .andExpect(status().isOk()).andExpect(model().attribute("currentPage", 1))
                .andExpect(model().attribute("size", 1));
        mvc.perform(get("/products").param("page", "2147483647").param("size", "2147483647"))
                .andExpect(status().isOk()).andExpect(model().attribute("size", 48));
    }

    @Test
    void invalidPricesAreRejectedAndZeroUpperBoundIsRespected() throws Exception {
        mvc.perform(get("/products").param("minPrice", "15000000").param("maxPrice", "5000000"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("filterError"))
                .andExpect(model().attribute("totalItems",0L));
        mvc.perform(get("/products").param("minPrice", "-5").param("maxPrice", "-1"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("filterError"))
                .andExpect(model().attribute("totalItems", 0L));
        mvc.perform(get("/products").param("maxPrice", "0"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalItems", 0L));
    }

    @Test
    void invalidFiltersAndEmptyOrMalformedInputDoNotCauseServerErrors() throws Exception {
        for (String id : List.of("-1", "0", "2147483647")) {
            for (String filter : List.of("category", "brand")) {
                mvc.perform(get("/products").param(filter, id).param("page", "2147483647"))
                        .andExpect(status().isOk()).andExpect(model().attribute("totalItems", 0L))
                        .andExpect(model().attribute("currentPage", 1));
            }
        }
        mvc.perform(get("/products").param("category", "").param("brand", "")
                        .param("minPrice", "").param("maxPrice", "").param("search", "   "))
                .andExpect(status().isOk());
        for (String parameter : List.of("category", "brand", "minPrice", "maxPrice", "page", "size")) {
            mvc.perform(get("/products").param(parameter, "not-a-number"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get("/products/0")).andExpect(status().isNotFound());
        mvc.perform(get("/products/-1")).andExpect(status().isNotFound());
    }

    @Test
    void searchIsEscapedAndStaleSessionCannotRenderAuthenticatedHeader() throws Exception {
        String payload = "\"><script>alert(1)</script>";
        mvc.perform(get("/products").param("search", payload))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString(payload))))
                .andExpect(content().string(containsString("&lt;script&gt;")));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userRole", "ADMIN");
        session.setAttribute("userId", 1);
        mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("href=\"/admin/dashboard\""))));
        assertNull(session.getAttribute("userRole"));
        assertNull(session.getAttribute("userId"));
    }

    @Test
    @Transactional(readOnly = true)
    void combinedFiltersHaveAccurateCountsAcrossAllPages() {
        Category cpu = categoryRepository.findByCodeIgnoreCase("CPU").orElseThrow();
        Brand amd = brandRepository.findBySlug("amd").orElseThrow();
        var expected = productRepository.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive()) && p.getCategory().getId().equals(cpu.getId())
                        && p.getBrand().getId().equals(amd.getId()) && p.getPrice().compareTo(new BigDecimal("4000000")) >= 0
                        && p.getPrice().compareTo(new BigDecimal("12000000")) <= 0
                        && p.getName().toLowerCase(Locale.ROOT).contains("ryzen"))
                .map(Product::getId).collect(java.util.stream.Collectors.toSet());
        assertFalse(expected.isEmpty());
        var seen = new HashSet<Integer>();
        for (int index = 0; index < expected.size(); index++) {
            var page = productRepository.filterActiveProducts(cpu.getId(), amd.getId(), new BigDecimal("4000000"),
                    new BigDecimal("12000000"), "Ryzen", "price_asc", PageRequest.of(index, 1));
            assertEquals(expected.size(), page.getTotalElements());
            assertTrue(seen.add(page.getContent().getFirst().getId()));
        }
        assertEquals(expected, seen);
    }

    @Test
    void galleryRendersWithoutThumbnailAndEscapesDynamicSpecifications() throws Exception {
        // In-memory fixture only: exercise the real Thymeleaf view without changing seeded products.
        var service = org.mockito.Mockito.mock(com.group4.ecommerceplatform.services.client.ProductService.class);
        var helper = org.mockito.Mockito.mock(com.group4.ecommerceplatform.security.CurrentUserHelper.class);
        org.mockito.Mockito.when(helper.getCurrentUser()).thenReturn(java.util.Optional.empty());
        var controller = new com.group4.ecommerceplatform.controllers.client.ClientProductController();
        org.springframework.test.util.ReflectionTestUtils.setField(controller, "productService", service);
        org.springframework.test.util.ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        Product fixture = new Product();
        fixture.setId(123);
        fixture.setName("Gallery CPU");
        fixture.setSku("GALLERY-TEST");
        fixture.setPrice(new BigDecimal("100"));
        fixture.setOriginalPrice(new BigDecimal("150"));
        var image = new com.group4.ecommerceplatform.entities.ProductImage();
        image.setImageUrl("/images/test-gallery.png");
        fixture.setImages(List.of(image));
        var spec = new com.group4.ecommerceplatform.entities.ProductSpecification();
        spec.setSpecName("<script>name</script>");
        spec.setSpecValue("<img src=x onerror=alert(1)>");
        fixture.setSpecifications(List.of(spec));
        org.mockito.Mockito.when(service.getProductById(123)).thenReturn(fixture);
        var resolver = new org.thymeleaf.spring6.view.ThymeleafViewResolver();
        resolver.setTemplateEngine(webContext.getBean(org.thymeleaf.spring6.SpringTemplateEngine.class));
        var renderer = MockMvcBuilders.standaloneSetup(controller).setViewResolvers(resolver).build();
        renderer.perform(get("/products/123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"mainProductImage\"")))
                .andExpect(content().string(containsString("src=\"/images/test-gallery.png\"")))
                .andExpect(content().string(containsString("data-src=\"/images/test-gallery.png\"")))
                .andExpect(content().string(containsString("&lt;script&gt;name&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<img src=x onerror=alert(1)>"))));
        fixture.setThumbnailUrl("/images/thumbnail.png");
        renderer.perform(get("/products/123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-src=\"/images/thumbnail.png\"")))
                .andExpect(content().string(containsString("data-src=\"/images/test-gallery.png\"")));
    }

    @Test
    void inactiveProductsAreNotFoundWithoutMutatingDatabase() {
        Product inactive = new Product();
        inactive.setIsActive(false);
        var repository = org.mockito.Mockito.mock(ProductRepository.class);
        org.mockito.Mockito.when(repository.findById(123)).thenReturn(java.util.Optional.of(inactive));
        var service = new com.group4.ecommerceplatform.services.client.impl.ProductServiceImpl();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "productRepository", repository);
        assertThrows(com.group4.ecommerceplatform.exceptions.NotFoundException.class, () -> service.getProductById(123));
        assertThrows(com.group4.ecommerceplatform.exceptions.NotFoundException.class, () -> service.getProductById(0));
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).save(org.mockito.ArgumentMatchers.any());
    }
}
