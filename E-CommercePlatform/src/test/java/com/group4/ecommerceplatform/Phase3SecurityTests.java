package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.controllers.socket.ChatController;
import com.group4.ecommerceplatform.dto.ChatMessageDto;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.socket.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class Phase3SecurityTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mvc;
    private User adminUser;
    private User customer1;
    private User customer2;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
        adminUser = userRepository.findByEmail("admin@pcgear.vn").orElseThrow();
        customer1 = userRepository.findByEmail("khach1@pcgear.vn").orElseThrow();
        customer2 = userRepository.findByEmail("khach2@pcgear.vn").orElseThrow();
    }

    @Test
    void publicEndpointsAreAccessibleWithoutLogin() throws Exception {
        for (String path : new String[]{"/products", "/products/1", "/auth/login", "/auth/register", "/reviews/product/1", "/api/user/current"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void unauthenticatedUsersAreBlockedFromAdminAndProtectedEndpoints() throws Exception {
        for (String path : new String[]{"/admin/dashboard", "/admin/products", "/admin/orders", "/cart", "/orders"}) {
            mvc.perform(get(path))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/auth/login"));
        }

        mvc.perform(get("/admin/messages/api/customers"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/chat/history/" + customer1.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void regularUserGetsForbiddenOnAdminRoutesAndAdminGetsOk() throws Exception {
        CustomUserDetails userDetails = new CustomUserDetails(customer1);
        CustomUserDetails adminDetails = new CustomUserDetails(adminUser);

        for (String path : new String[]{"/admin/dashboard", "/admin/products", "/admin/orders"}) {
            mvc.perform(get(path).with(user(userDetails)))
                    .andExpect(status().isForbidden());
        }

        mvc.perform(get("/admin/messages/api/customers").with(user(userDetails)))
                .andExpect(status().isForbidden());

        for (String path : new String[]{"/admin/dashboard", "/admin/products", "/admin/orders", "/admin/messages/api/customers"}) {
            mvc.perform(get(path).with(user(adminDetails)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void chatHistoryBlocksCrossUserIdor() throws Exception {
        CustomUserDetails user1 = new CustomUserDetails(customer1);
        CustomUserDetails admin = new CustomUserDetails(adminUser);

        // Chính chủ xem được lịch sử của mình
        mvc.perform(get("/api/chat/history/" + customer1.getId()).with(user(user1)))
                .andExpect(status().isOk());

        // Không được xem lịch sử của user khác
        mvc.perform(get("/api/chat/history/" + customer2.getId()).with(user(user1)))
                .andExpect(status().isForbidden());

        // Admin xem được lịch sử khách hàng
        mvc.perform(get("/api/chat/history/" + customer1.getId()).with(user(admin)))
                .andExpect(status().isOk());
    }

    @Test
    void formLoginWithBcryptRedirectsByRoleAndRejectsWrongPassword() throws Exception {
        mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("email", "admin@pcgear.vn")
                        .param("password", "Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("email", "khach1@pcgear.vn")
                        .param("password", "User@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        mvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("email", "khach1@pcgear.vn")
                        .param("password", "WrongPassword123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error=true"));
    }

    @Test
    void csrfProtectsStateChangingRoutesWhileAllowingMomoWebhook() throws Exception {
        CustomUserDetails user1 = new CustomUserDetails(customer1);

        // Thiếu CSRF bị chặn 403
        mvc.perform(post("/cart/add")
                        .with(user(user1))
                        .param("productId", "1")
                        .param("quantity", "1"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tư vấn CPU\"}"))
                .andExpect(status().isForbidden());

        // Có CSRF cho phép gọi /chat
        mvc.perform(post("/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tư vấn CPU\"}"))
                .andExpect(status().isOk());

        // Webhook MoMo bỏ qua CSRF và vào controller (JSON rỗng -> 400 Bad Request, không phải 403)
        mvc.perform(post("/payment/momo/notify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logoutRequiresCsrfAndRedirectsToLoginLogout() throws Exception {
        CustomUserDetails user1 = new CustomUserDetails(customer1);

        mvc.perform(post("/auth/logout").with(user(user1)))
                .andExpect(status().isForbidden());

        mvc.perform(post("/auth/logout").with(user(user1)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?logout=true"));
    }

    @Test
    void loginRotatesSessionAndLogoutInvalidatesItAndClearsCookie() throws Exception {
        var original = new org.springframework.mock.web.MockHttpSession();
        String originalId = original.getId();
        var result = mvc.perform(post("/auth/login").session(original).with(csrf())
                        .param("email", customer1.getEmail()).param("password", "User@123"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var authenticated = (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(authenticated);
        assertNotEquals(originalId, authenticated.getId());
        assertNotNull(authenticated.getAttribute("SPRING_SECURITY_CONTEXT"));
        var getLogout = mvc.perform(get("/auth/logout").session(authenticated)).andReturn();
        assertNotEquals("/auth/login?logout=true", getLogout.getResponse().getRedirectedUrl());
        assertFalse(authenticated.isInvalid());
        mvc.perform(get("/orders").session(authenticated)).andExpect(status().isOk());
        mvc.perform(post("/auth/logout").session(authenticated).with(csrf()))
                .andExpect(redirectedUrl("/auth/login?logout=true"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));
        assertTrue(authenticated.isInvalid());
    }

    @Test
    void legacySessionAttributesDoNotAuthenticateOrGrantAdmin() throws Exception {
        var forged = new org.springframework.mock.web.MockHttpSession();
        forged.setAttribute("userId", adminUser.getId());
        forged.setAttribute("userRole", "ADMIN");
        forged.setAttribute("user", adminUser);
        mvc.perform(get("/admin/dashboard").session(forged)).andExpect(redirectedUrl("/auth/login"));
        mvc.perform(get("/cart").session(forged)).andExpect(redirectedUrl("/auth/login"));
        mvc.perform(get("/api/chat/history/" + adminUser.getId()).session(forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void renderedCsrfTokenWorksInAjaxHeaderAndFormsContainToken() throws Exception {
        var page = mvc.perform(get("/products")).andExpect(status().isOk()).andReturn();
        var token = (org.springframework.security.web.csrf.CsrfToken)
                page.getRequest().getAttribute(org.springframework.security.web.csrf.CsrfToken.class.getName());
        assertTrue(page.getResponse().getContentAsString().contains("name=\"_csrf\""));
        mvc.perform(post("/chat").session((org.springframework.mock.web.MockHttpSession) page.getRequest().getSession())
                        .header(token.getHeaderName(), token.getToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"CPU\"}"))
                .andExpect(status().isOk());
        var login = mvc.perform(get("/auth/login")).andReturn().getResponse().getContentAsString();
        assertTrue(login.contains("name=\"_csrf\" type=\"hidden\"")
                || login.contains("type=\"hidden\" name=\"_csrf\""));
    }

    @Test
    void sockJsRejectsCrossOriginAndAllowsAuthenticatedSameOriginWithoutHttpCsrf() throws Exception {
        var customer = new CustomUserDetails(customer1);
        mvc.perform(get("/ws-chat/info").with(user(customer)).header("Origin", "http://localhost:9999"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/ws-chat/info").with(user(customer)).header("Origin", "http://localhost"))
                .andExpect(status().isOk());
        // An absent SockJS session reaches transport handling (404), rather than failing HTTP CSRF (403).
        mvc.perform(post("/ws-chat/000/missing/xhr_send").with(user(customer))
                        .header("Origin", "http://localhost").contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidPathVariablesAndUnknownRoutesKeepClientErrorStatuses() throws Exception {
        var customer = new CustomUserDetails(customer1);
        mvc.perform(get("/reviews/status/not-an-id/1").with(user(customer))).andExpect(status().isBadRequest());
        mvc.perform(get("/unknown-phase3-route").with(user(customer))).andExpect(status().isNotFound());
    }

    @Test
    void websocketChatControllerDerivesSenderFromPrincipalAndBlocksNonAdminReply() {
        ChatController controller = new ChatController();
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        ChatService chatService = mock(ChatService.class);
        CurrentUserHelper helper = mock(CurrentUserHelper.class);
        UserRepository repo = mock(UserRepository.class);

        ReflectionTestUtils.setField(controller, "messagingTemplate", template);
        ReflectionTestUtils.setField(controller, "chatService", chatService);
        ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        ReflectionTestUtils.setField(controller, "userRepository", repo);

        CustomUserDetails u1Details = new CustomUserDetails(customer1);
        var authUser = new UsernamePasswordAuthenticationToken(u1Details, null, u1Details.getAuthorities());
        when(helper.getCurrentUser(authUser)).thenReturn(Optional.of(customer1));
        when(helper.isAdmin(authUser)).thenReturn(false);

        // Khách giả mạo senderId = 999 trong payload vẫn phải bị ghi đè bằng ID thật từ Principal
        ChatMessageDto spoofed = ChatMessageDto.builder()
                .senderId(999L)
                .senderName("Fake Admin")
                .content("Xin chào shop")
                .build();
        controller.sendToAdmin(spoofed, authUser);

        ArgumentCaptor<ChatMessageDto> captor = ArgumentCaptor.forClass(ChatMessageDto.class);
        verify(chatService).saveMessage(captor.capture());
        assertEquals(customer1.getId().longValue(), captor.getValue().getSenderId());
        assertEquals(customer1.getFullName(), captor.getValue().getSenderName());
        assertNull(captor.getValue().getReceiverId());
        verify(template).convertAndSend(eq("/topic/admin/messages"), any(ChatMessageDto.class));

        // Khách thường không được gọi sendToUser
        assertThrows(AccessDeniedException.class, () -> controller.sendToUser(spoofed, authUser));
    }
}
