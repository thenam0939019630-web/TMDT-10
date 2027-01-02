package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.dto.PasswordChangeDto;
import com.group4.ecommerceplatform.dto.ProfileUpdateDto;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.impl.AccountServiceImpl;
import com.group4.ecommerceplatform.controllers.client.AccountController;
import com.group4.ecommerceplatform.services.client.AccountService;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Group 8B tests: Account Profile, Password Change, Shipping Address pre-fill,
 * and About / Contact / Warranty / Return / Shipping info pages.
 * Never mutates PCGearDB.
 */
@SpringBootTest
class Phase8AccountAndInfoTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    private MockMvc mvc;
    private User customer;
    private CustomUserDetails customerDetails;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        customer = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        customerDetails = new CustomUserDetails(customer);
    }

    @Test
    void infoAndPolicyPagesRenderPubliclyWithoutLegacyBranding() throws Exception {
        String[] paths = {
                "/about",
                "/contact",
                "/policies/warranty",
                "/policies/return",
                "/policies/shipping"
        };
        for (String path : paths) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("PCGear")))
                    .andExpect(content().string(not(containsString("TechStore"))))
                    .andExpect(content().string(not(containsString("laptop_mac"))));
        }
    }

    @Test
    void contactFormValidatesInputAndEnforcesCsrf() throws Exception {
        // Missing CSRF -> 403
        mvc.perform(post("/contact")
                        .param("fullName", "Nguyen Van A")
                        .param("email", "a@example.com")
                        .param("subject", "Tu van")
                        .param("message", "Toi can tu van cau hinh PC gaming 2K."))
                .andExpect(status().isForbidden());

        // Invalid email -> flash error
        mvc.perform(post("/contact")
                        .with(csrf())
                        .param("fullName", "Nguyen Van A")
                        .param("email", "not-an-email")
                        .param("subject", "Tu van")
                        .param("message", "Toi can tu van cau hinh PC gaming 2K."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contact"))
                .andExpect(flash().attributeExists("contactError"));

        // Valid submission -> flash success without promising automated email
        mvc.perform(post("/contact")
                        .with(csrf())
                        .param("fullName", "Nguyen Van A")
                        .param("email", "a@example.com")
                        .param("phone", "0901234567")
                        .param("subject", "Tu van build PC")
                        .param("message", "Toi can tu van cau hinh PC gaming 2K tam 30 trieu."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contact"))
                .andExpect(flash().attributeExists("contactSuccess"));
    }

    @Test
    void accountProfileRequiresAuthAndCsrfAndRendersUserData() throws Exception {
        // Guest redirected to login
        mvc.perform(get("/account/profile"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        // Authenticated user sees profile + shipping address + CSRF tokens
        mvc.perform(get("/account/profile").with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(customer.getEmail())))
                .andExpect(content().string(containsString(customer.getFullName())))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("/account/change-password")));

        // Missing CSRF on profile update / password change -> 403
        mvc.perform(post("/account/profile")
                        .with(user(customerDetails))
                        .param("fullName", "Updated"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/account/change-password")
                        .with(user(customerDetails))
                        .param("currentPassword", "User@123")
                        .param("newPassword", "NewPass@123")
                        .param("confirmPassword", "NewPass@123"))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional(readOnly = true)
    void checkoutPreFillsSavedAddressAndPhoneFromUserProfile() throws Exception {
        CartService mockCart = mock(CartService.class);
        Product sample = productRepository.findBySku("CPU-AMD-7600").orElseThrow();
        CartProduct cp = new CartProduct();
        cp.setProductId(sample.getId());
        cp.setProduct(sample);
        cp.setQuantity(1);
        when(mockCart.getCartItems(customer.getId())).thenReturn(List.of(cp));
        when(mockCart.calculateCartTotal(customer.getId())).thenReturn(sample.getPrice());
        when(mockCart.getCartItemCount(customer.getId())).thenReturn(1);

        var cartController = webContext.getBean(com.group4.ecommerceplatform.controllers.client.ClientCartController.class);
        CartService original = (CartService) ReflectionTestUtils.getField(cartController, "cartService");
        try {
            ReflectionTestUtils.setField(cartController, "cartService", mockCart);
            mvc.perform(get("/cart/checkout").with(user(customerDetails)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(customer.getPhone())))
                    .andExpect(content().string(containsString(customer.getAddress())))
                    .andExpect(content().string(containsString("/account/profile")));
        } finally {
            ReflectionTestUtils.setField(cartController, "cartService", original);
        }
    }

    @Test
    void accountServiceUpdatesProfileSafelyAndEnforcesBcryptPasswordRules() {
        UserRepository mockRepo = mock(UserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder(10);
        AccountServiceImpl service = new AccountServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", mockRepo);
        ReflectionTestUtils.setField(service, "passwordEncoder", encoder);

        User u = new User();
        u.setId(9);
        u.setEmail("member@pcgear.vn");
        u.setFullName("Old Name");
        u.setPhone("0900000001");
        u.setAddress("Old Address");
        u.setRole("USER");
        u.setIsActive(true);
        u.setPassword(encoder.encode("OldPass@123"));

        when(mockRepo.findById(9)).thenReturn(Optional.of(u));
        when(mockRepo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        // Update profile succeeds and never touches email/role/isActive/password
        ProfileUpdateDto profileDto = new ProfileUpdateDto();
        profileDto.setFullName("  Nguyen Minh Khoa  ");
        profileDto.setPhone("0909888777");
        profileDto.setAddress("165 Vo Van Ngan, TP. Thu Duc");
        User updated = service.updateProfile(9, profileDto);
        assertEquals("Nguyen Minh Khoa", updated.getFullName());
        assertEquals("0909888777", updated.getPhone());
        assertEquals("165 Vo Van Ngan, TP. Thu Duc", updated.getAddress());
        assertEquals("member@pcgear.vn", updated.getEmail());
        assertEquals("USER", updated.getRole());
        assertTrue(updated.getIsActive());

        // Reject invalid phone and short name
        ProfileUpdateDto badPhone = new ProfileUpdateDto();
        badPhone.setFullName("Valid Name");
        badPhone.setPhone("abc-invalid");
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile(9, badPhone));

        ProfileUpdateDto shortName = new ProfileUpdateDto();
        shortName.setFullName("A");
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile(9, shortName));

        // Change password rejects wrong current password
        PasswordChangeDto wrongCurrent = new PasswordChangeDto();
        wrongCurrent.setCurrentPassword("WrongPass");
        wrongCurrent.setNewPassword("NewPass@456");
        wrongCurrent.setConfirmPassword("NewPass@456");
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(9, wrongCurrent));

        // Reject confirm mismatch
        PasswordChangeDto mismatch = new PasswordChangeDto();
        mismatch.setCurrentPassword("OldPass@123");
        mismatch.setNewPassword("NewPass@456");
        mismatch.setConfirmPassword("Different@456");
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(9, mismatch));

        // Reject password > 72 UTF-8 bytes
        PasswordChangeDto tooLong = new PasswordChangeDto();
        tooLong.setCurrentPassword("OldPass@123");
        String over72 = "a" + "ệ".repeat(24);
        tooLong.setNewPassword(over72);
        tooLong.setConfirmPassword(over72);
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(9, tooLong));

        // Valid change password updates BCrypt hash
        PasswordChangeDto validPwd = new PasswordChangeDto();
        validPwd.setCurrentPassword("OldPass@123");
        validPwd.setNewPassword("NewPass@456");
        validPwd.setConfirmPassword("NewPass@456");
        service.changePassword(9, validPwd);
        assertTrue(encoder.matches("NewPass@456", u.getPassword()));
        assertFalse(encoder.matches("OldPass@123", u.getPassword()));
    }

    @Test
    void profilePostsIgnoreInjectedFieldsAndPersistSanitizedPrincipalForBothRoles() throws Exception {
        var controller = webContext.getBean(AccountController.class);
        AccountService original = (AccountService) ReflectionTestUtils.getField(controller, "accountService");
        try {
            for (String role : List.of("USER", "ADMIN")) {
                User fixture = accountFixture(role);
                fixture.setId(userRepository.findByEmail("ADMIN".equals(role) ? "admin@pcgear.vn" : "khach1@pcgear.vn").orElseThrow().getId());
                String originalHash = fixture.getPassword();
                UserRepository repo = mock(UserRepository.class);
                when(repo.findById(fixture.getId())).thenReturn(Optional.of(fixture));
                when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
                AccountServiceImpl service = new AccountServiceImpl();
                ReflectionTestUtils.setField(service, "userRepository", repo);
                ReflectionTestUtils.setField(service, "passwordEncoder", new BCryptPasswordEncoder());
                ReflectionTestUtils.setField(controller, "accountService", service);

                var result = mvc.perform(post("/account/profile").with(csrf())
                                .with(user(new CustomUserDetails(fixture)))
                                .param("fullName", "Updated Name").param("phone", "0901234567")
                                .param("address", "New Address").param("id", "98765")
                                .param("role", "SUPERADMIN").param("isActive", "false")
                                .param("email", "injected@example.com").param("password", "injected"))
                        .andExpect(redirectedUrl("/account/profile"))
                        .andExpect(flash().attributeExists("profileSuccess")).andReturn();
                assertEquals(role, fixture.getRole());
                assertEquals("fixture@pcgear.vn", fixture.getEmail());
                assertTrue(fixture.getIsActive());
                assertEquals(originalHash, fixture.getPassword());
                verify(repo).save(fixture);
                verify(repo, never()).findById(98765);
                MockHttpSession session = (MockHttpSession) result.getRequest().getSession();
                SecurityContext context = (SecurityContext) session.getAttribute(
                        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(context);
                assertTrue(context.getAuthentication().getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + role)));
                assertNull(context.getAuthentication().getCredentials());
                assertNull(((CustomUserDetails) context.getAuthentication().getPrincipal()).getPassword());
                assertNull(((User) session.getAttribute("user")).getPassword());
                var next = mvc.perform(get("/account/profile").session(session))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("Updated Name")))
                        .andExpect(content().string(not(containsString(originalHash)))).andReturn();
                assertNull(((User) next.getModelAndView().getModel().get("accountUser")).getPassword());
            }
        } finally {
            ReflectionTestUtils.setField(controller, "accountService", original);
        }
    }

    @Test
    void passwordPostsClearSecretsOnFailureAndSuccessAndKeepSessionAuthenticated() throws Exception {
        var controller = webContext.getBean(AccountController.class);
        AccountService original = (AccountService) ReflectionTestUtils.getField(controller, "accountService");
        User fixture = accountFixture("ADMIN");
        fixture.setId(userRepository.findByEmail("admin@pcgear.vn").orElseThrow().getId());
        UserRepository repo = mock(UserRepository.class);
        when(repo.findById(fixture.getId())).thenReturn(Optional.of(fixture));
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        AccountServiceImpl service = new AccountServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", repo);
        ReflectionTestUtils.setField(service, "passwordEncoder", encoder);
        ReflectionTestUtils.setField(controller, "accountService", service);
        try {
            var failed = mvc.perform(post("/account/change-password").with(csrf())
                            .with(user(new CustomUserDetails(fixture)))
                            .param("currentPassword", "WrongSecret").param("newPassword", "NewPass@456")
                            .param("confirmPassword", "NewPass@456"))
                    .andExpect(flash().attributeExists("passwordError")).andReturn();
            assertFalse(failed.getFlashMap().containsKey("passwordForm"));
            assertFalse(failed.getFlashMap().toString().contains("WrongSecret"));
            var success = mvc.perform(post("/account/change-password").with(csrf())
                            .with(user(new CustomUserDetails(fixture)))
                            .param("currentPassword", "OldPass@123").param("newPassword", "NewPass@456")
                            .param("confirmPassword", "NewPass@456").param("role", "USER"))
                    .andExpect(redirectedUrl("/account/profile#security"))
                    .andExpect(flash().attributeExists("passwordSuccess")).andReturn();
            assertFalse(success.getFlashMap().containsKey("passwordForm"));
            assertTrue(encoder.matches("NewPass@456", fixture.getPassword()));
            var session = (MockHttpSession) success.getRequest().getSession();
            mvc.perform(get("/account/profile").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("NewPass@456"))))
                    .andExpect(content().string(not(containsString(fixture.getPassword()))));
            SecurityContext context = (SecurityContext) session.getAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            assertNull(((CustomUserDetails) context.getAuthentication().getPrincipal()).getPassword());
            assertTrue(context.getAuthentication().getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        } finally {
            ReflectionTestUtils.setField(controller, "accountService", original);
        }
    }

    @Test
    void passwordRejectsShortSameAndOversizedCurrentAndAcceptsExactly72Utf8Bytes() {
        User fixture = accountFixture("USER");
        UserRepository repo = mock(UserRepository.class);
        when(repo.findById(fixture.getId())).thenReturn(Optional.of(fixture));
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        AccountServiceImpl service = new AccountServiceImpl();
        ReflectionTestUtils.setField(service, "userRepository", repo);
        ReflectionTestUtils.setField(service, "passwordEncoder", encoder);
        PasswordChangeDto form = new PasswordChangeDto();
        form.setCurrentPassword("OldPass@123");
        for (String rejected : List.of("12345", "OldPass@123", "ệ".repeat(25))) {
            form.setNewPassword(rejected);
            form.setConfirmPassword(rejected);
            assertThrows(IllegalArgumentException.class, () -> service.changePassword(9, form));
        }
        form.setCurrentPassword("a".repeat(73));
        form.setNewPassword("NewPass@456");
        form.setConfirmPassword("NewPass@456");
        assertThrows(IllegalArgumentException.class, () -> service.changePassword(9, form));
        verify(repo, never()).save(any());
        form.setCurrentPassword("OldPass@123");
        form.setNewPassword("ệ".repeat(24));
        form.setConfirmPassword(form.getNewPassword());
        service.changePassword(9, form);
        assertTrue(encoder.matches(form.getNewPassword(), fixture.getPassword()));
    }

    @Test
    void contactRejectsOversizedFieldsAndPunctuationPhoneAndEscapesReflectedInput() throws Exception {
        for (String field : List.of("fullName", "email", "phone", "subject", "message")) {
            var params = new org.springframework.util.LinkedMultiValueMap<String, String>();
            params.set("fullName", "Valid Name");
            params.set("email", "a@example.com");
            params.set("phone", "0901234567");
            params.set("subject", "Valid subject");
            params.set("message", "Valid message for contact");
            params.set(field, "x".repeat(1001));
            var request = post("/contact").with(csrf()).params(params);
            mvc.perform(request).andExpect(flash().attributeExists("contactError"));
        }
        mvc.perform(post("/contact").with(csrf()).param("fullName", "Valid Name")
                        .param("email", "a@example.com").param("phone", "++++++++")
                        .param("subject", "Valid subject").param("message", "Valid contact message"))
                .andExpect(flash().attributeExists("contactError"));
        var result = mvc.perform(post("/contact").with(csrf())
                        .param("fullName", "<script>alert(1)</script>").param("email", "a@example.com")
                        .param("subject", "<img src=x onerror=alert(1)>")
                        .param("message", "Valid contact message"))
                .andExpect(flash().attributeExists("contactSuccess")).andReturn();
        mvc.perform(get("/contact").flashAttrs(result.getFlashMap()))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("Đã lưu yêu cầu liên hệ")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        for (String path : List.of("/account/profile", "/account/change-password")) {
            mvc.perform(post(path).with(csrf())).andExpect(redirectedUrl("/auth/login"));
        }
    }

    private User accountFixture(String role) {
        User fixture = new User();
        fixture.setId(9);
        fixture.setEmail("fixture@pcgear.vn");
        fixture.setFullName("Fixture User");
        fixture.setRole(role);
        fixture.setIsActive(true);
        fixture.setPassword(new BCryptPasswordEncoder().encode("OldPass@123"));
        return fixture;
    }
}
