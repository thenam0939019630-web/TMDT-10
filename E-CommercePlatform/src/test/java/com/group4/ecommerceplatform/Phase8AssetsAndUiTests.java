package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.ProductImage;
import com.group4.ecommerceplatform.repositories.ProductImageRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Group 8A verification: local real hardware images, brand assets, and mobile responsive navigation.
 * Read-only against PCGearDB.
 */
@SpringBootTest
class Phase8AssetsAndUiTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductImageRepository productImageRepository;

    @Autowired
    private com.group4.ecommerceplatform.repositories.UserRepository userRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void jpegAssetsDecodeAndAllSqlScriptsReferenceExactlyThirtyFiles() throws Exception {
        Path directory = Path.of("src/main/resources/static/images/products");
        Set<String> filenames;
        try (var files = Files.list(directory)) {
            filenames = files.filter(p -> p.toString().endsWith(".jpg"))
                    .map(p -> p.getFileName().toString()).collect(Collectors.toSet());
        }
        assertEquals(30, filenames.size());
        for (String filename : filenames) {
            var image = ImageIO.read(directory.resolve(filename).toFile());
            assertNotNull(image, "Undecodable image " + filename);
            assertTrue(image.getWidth() >= 300 && image.getHeight() >= 200, filename);
        }
        assertNotNull(ImageIO.read(Path.of("src/main/resources/static/images/brand/hero-pcgear-rig.jpg").toFile()));
        var pattern = java.util.regex.Pattern.compile("/images/products/([a-z0-9-]+\\.jpg)");
        for (String script : List.of("pcgear_db.sql", "phase8_update_product_images.sql", "neon.sql")) {
            var matcher = pattern.matcher(Files.readString(Path.of("../database", script)));
            Set<String> references = new java.util.HashSet<>();
            while (matcher.find()) references.add(matcher.group(1));
            assertEquals(filenames, references, script);
        }
    }

    @Test
    void allThirtySeededProductsUseLocalImagesWithZeroPlaceholders() throws Exception {
        List<Product> products = productRepository.findAll();
        assertTrue(products.size() >= 30, "Expected at least 30 seeded products");

        for (Product product : products) {
            String thumb = product.getThumbnailUrl();
            assertNotNull(thumb, "Missing thumbnail for SKU " + product.getSku());
            assertFalse(thumb.contains("placehold.co"), "Placeholder URL remains for SKU " + product.getSku());
            assertTrue(thumb.startsWith("/images/products/"), "Expected local image path for SKU " + product.getSku() + " but got " + thumb);

            Path filePath = Path.of("src/main/resources/static" + thumb);
            assertTrue(Files.exists(filePath), "Missing static image file: " + filePath);
            assertTrue(Files.size(filePath) > 5_000, "Image file suspiciously small: " + filePath);
            assertTrue(new ClassPathResource("static" + thumb).exists(), "Missing classpath resource: static" + thumb);
        }

        List<ProductImage> images = productImageRepository.findAll();
        assertTrue(images.size() >= 30);
        for (ProductImage img : images) {
            assertNotNull(img.getImageUrl());
            assertFalse(img.getImageUrl().contains("placehold.co"),
                    "Placeholder URL remains in product_images id=" + img.getId());
        }

        // Verify sample static assets are served publicly with HTTP 200
        mvc.perform(get("/images/brand/pcgear-logo.svg")).andExpect(status().isOk());
        mvc.perform(get("/images/brand/hero-pcgear-rig.jpg")).andExpect(status().isOk());
        mvc.perform(get("/images/products/cpu-amd-7600.jpg")).andExpect(status().isOk());
        mvc.perform(get("/images/products/gpu-msi-4070sv.jpg")).andExpect(status().isOk());
        mvc.perform(get("/client/js/mobile-nav.js")).andExpect(status().isOk());
    }

    @Test
    void authenticatedHeaderHasTwoCsrfProtectedPostLogoutForms() throws Exception {
        var session = new org.springframework.mock.web.MockHttpSession();
        var customer = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        session.setAttribute("user", customer);
        session.setAttribute("userRole", "USER");
        String html = mvc.perform(get("/").session(session).with(
                        org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
                                new com.group4.ecommerceplatform.security.CustomUserDetails(customer))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var forms = java.util.regex.Pattern.compile("<form[^>]*action=\"/auth/logout\"[^>]*>(.*?)</form>", java.util.regex.Pattern.DOTALL).matcher(html);
        int count = 0;
        while (forms.find()) {
            assertTrue(forms.group().contains("method=\"post\""));
            assertTrue(forms.group(1).contains("name=\"_csrf\""));
            count++;
        }
        assertEquals(2, count);
    }

    @Test
    void homepageRendersCustomBrandLogoHeroBannerAndMobileDrawer() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/images/brand/pcgear-logo.png")))
                .andExpect(content().string(containsString("/images/brand/hero-pcgear-rig.jpg")))
                .andExpect(content().string(containsString("id=\"mobileMenuToggle\"")))
                .andExpect(content().string(containsString("id=\"mobileNavDrawer\"")))
                .andExpect(content().string(containsString("/client/js/mobile-nav.js")))
                .andExpect(content().string(not(containsString("placehold.co"))));
    }
}
