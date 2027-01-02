package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.config.WebSocketConfig;
import com.group4.ecommerceplatform.controllers.auth.AuthController;
import com.group4.ecommerceplatform.controllers.client.ChatHistoryController;
import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.exceptions.GlobalExceptionHandler;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.*;
import com.group4.ecommerceplatform.services.auth.AuthService;
import com.group4.ecommerceplatform.services.auth.impl.AuthServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.OrderServiceImpl;
import com.group4.ecommerceplatform.services.client.impl.ReviewServiceImpl;
import com.group4.ecommerceplatform.services.socket.ChatService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Security regression tests use mocks for every mutation; no database is changed. */
class Phase3RegressionTests {
    static class CapturedChannel extends ChannelRegistration {
        ChannelInterceptor interceptor() { return getInterceptors().getFirst(); }
    }

    @Test
    void staffCanOnlySubscribeToRefreshAndRevokedPrincipalCannotSubscribe() {
        var config = new WebSocketConfig();
        var repo = mock(UserRepository.class);
        ReflectionTestUtils.setField(config, "users", repo);
        var channel = new CapturedChannel();
        config.configureClientInboundChannel(channel);
        User agent = new User();
        agent.setId(42);
        agent.setRole("STAFF");
        var principal = new CustomUserDetails(agent);
        var auth = new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities());
        when(repo.existsByIdAndRoleAndIsActiveTrueAndSessionVersion(42,"STAFF",0)).thenReturn(true);
        var interceptor = channel.interceptor();
        assertNotNull(interceptor.preSend(frame(StompCommand.SUBSCRIBE,"/topic/support",auth),null));
        for (String path : List.of("/topic/admin/messages","/user/topic/messages","/topic/**","/topic/messages-user123")) {
            assertThrows(AccessDeniedException.class,()->interceptor.preSend(frame(StompCommand.SUBSCRIBE,path,auth),null));
        }
        for (String path : List.of("/app/chat.sendToAdmin","/app/chat.sendToUser","/topic/support")) {
            assertThrows(AccessDeniedException.class,()->interceptor.preSend(frame(StompCommand.SEND,path,auth),null));
        }
        when(repo.existsByIdAndRoleAndIsActiveTrueAndSessionVersion(42,"STAFF",0)).thenReturn(false);
        assertThrows(AccessDeniedException.class,()->interceptor.preSend(frame(StompCommand.SUBSCRIBE,"/topic/support",auth),null));
    }

    private Authentication authentication(boolean admin) {
        return new UsernamePasswordAuthenticationToken("test@example.invalid", "unused",
                AuthorityUtils.createAuthorityList(admin ? "ROLE_ADMIN" : "ROLE_USER"));
    }

    private Message<?> frame(StompCommand command, String destination, Authentication auth) {
        var accessor = StompHeaderAccessor.create(command);
        accessor.setUser(auth);
        if (destination != null) accessor.setDestination(destination);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void stompRejectsWildcardAndOtherUserSubscriptionsIncludingForAdmins() {
        var channel = new CapturedChannel();
        new WebSocketConfig().configureClientInboundChannel(channel);
        for (boolean admin : new boolean[]{false, true}) {
            for (String destination : new String[]{"/topic/**", "/topic/*/messages", "/**",
                    "/topic/messages-user123", "/user/other/topic/messages", "/user/**", "/topic/admin/**"}) {
                assertThrows(AccessDeniedException.class, () -> channel.interceptor().preSend(
                        frame(StompCommand.SUBSCRIBE, destination, authentication(admin)), null), destination);
            }
            assertDoesNotThrow(() -> channel.interceptor().preSend(
                    frame(StompCommand.SUBSCRIBE, "/user/topic/messages", authentication(admin)), null));
        }
        assertThrows(AccessDeniedException.class, () -> channel.interceptor().preSend(
                frame(StompCommand.SUBSCRIBE, "/topic/admin/messages", authentication(false)), null));
        assertDoesNotThrow(() -> channel.interceptor().preSend(
                frame(StompCommand.SUBSCRIBE, "/topic/admin/messages", authentication(true)), null));
    }

    @Test
    void stompRejectsDirectBrokerPublishingAndUnauthenticatedFrames() {
        var channel = new CapturedChannel();
        new WebSocketConfig().configureClientInboundChannel(channel);
        for (boolean admin : new boolean[]{false, true}) {
            for (String destination : new String[]{"/topic/admin/messages", "/topic/messages-user123",
                    "/user/topic/messages", "/app/unknown"}) {
                assertThrows(AccessDeniedException.class, () -> channel.interceptor().preSend(
                        frame(StompCommand.SEND, destination, authentication(admin)), null));
            }
            assertDoesNotThrow(() -> channel.interceptor().preSend(
                    frame(StompCommand.SEND, "/app/chat.sendToAdmin", authentication(admin)), null));
        }
        assertThrows(AccessDeniedException.class, () -> channel.interceptor().preSend(
                frame(StompCommand.SEND, "/app/chat.sendToUser", authentication(false)), null));
        assertDoesNotThrow(() -> channel.interceptor().preSend(
                frame(StompCommand.SEND, "/app/chat.sendToUser", authentication(true)), null));
        for (StompCommand command : List.of(StompCommand.CONNECT, StompCommand.SEND, StompCommand.SUBSCRIBE)) {
            assertThrows(AccessDeniedException.class, () -> channel.interceptor().preSend(frame(command, null, null), null));
        }
    }

    @Test
    void registrationIgnoresEntityIdentityRolesAndNestedRelations() throws Exception {
        var controller = new AuthController();
        var service = mock(AuthService.class);
        ReflectionTestUtils.setField(controller, "authService", service);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(post("/auth/register").param("id", "1").param("role", "ADMIN")
                        .param("isActive", "false").param("cart.id", "99")
                        .param("fullName", "New User").param("email", "new@example.invalid")
                        .param("password", "Password123").param("confirmPassword", "Password123"))
                .andExpect(redirectedUrl("/auth/login"));
        var captured = ArgumentCaptor.forClass(User.class);
        verify(service).register(captured.capture());
        assertNull(captured.getValue().getId());
        assertNull(captured.getValue().getCart());
        assertEquals("USER", captured.getValue().getRole());
        assertTrue(captured.getValue().getIsActive());
    }

    @Test
    void registrationServiceRejectsExistingIdentityBeforeRepositoryAccess() {
        var service = new AuthServiceImpl();
        var users = mock(UserRepository.class);
        ReflectionTestUtils.setField(service, "userRepository", users);
        var user = new User();
        user.setId(1);
        assertThrows(IllegalArgumentException.class, () -> service.register(user));
        verifyNoInteractions(users);
    }

    @Test
    void chatHistoryRejectsLongIdThatTruncatesToCurrentUserId() {
        var controller = new ChatHistoryController();
        var helper = mock(CurrentUserHelper.class);
        var service = mock(ChatService.class);
        ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        ReflectionTestUtils.setField(controller, "chatService", service);
        when(helper.getCurrentUserId()).thenReturn(1);
        assertEquals(403, controller.getChatHistory(4294967297L).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void reviewAndOrderMutationsRejectOtherOwnersBeforeSaving() {
        var user = new User(); user.setId(1);
        var owner = new User(); owner.setId(2);
        var order = new Order(); order.setId(4); order.setUser(owner); order.setShippingStatus("DELIVERING");
        var users = mock(UserRepository.class);
        var orders = mock(OrderRepository.class);
        var reviews = mock(ReviewRepository.class);
        when(users.findById(1)).thenReturn(Optional.of(user));
        when(orders.findById(4)).thenReturn(Optional.of(order));
        var reviewService = new ReviewServiceImpl();
        ReflectionTestUtils.setField(reviewService, "userRepository", users);
        ReflectionTestUtils.setField(reviewService, "orderRepository", orders);
        ReflectionTestUtils.setField(reviewService, "reviewRepository", reviews);
        assertFalse(reviewService.canUserReviewProductForOrder(1, 4, 1));
        assertThrows(SecurityException.class, () -> reviewService.submitReview(1, 4, 1, 5, "Review content"));
        verifyNoInteractions(reviews);
        var orderService = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderService, "orderRepository", orders);
        assertThrows(RuntimeException.class, () -> orderService.getOrderDetail(4, 1));
        assertThrows(RuntimeException.class, () -> orderService.confirmReceived(4, 1));
        verify(orders, never()).save(any());
    }

    @RestController
    static class ErrorProbe {
        @GetMapping("/api/probe/{id}") String typed(@PathVariable Integer id) { return "ok"; }
        @PostMapping("/api/probe") String json(@RequestBody java.util.Map<String, Object> body) { return "ok"; }
        @GetMapping("/api/invalid") String invalid() { throw new IllegalArgumentException(); }
    }

    @Test
    void mvcInputErrorsKeepTheir400Or405InsteadOfBecoming500() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ErrorProbe())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/probe/not-an-integer")).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/probe/1")).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/probe").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/invalid")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void generalHandlerPropagatesAuthenticationExceptions() {
        var failure = new BadCredentialsException("internal detail");
        assertSame(failure, assertThrows(BadCredentialsException.class, () ->
                new GlobalExceptionHandler().handleGeneral(failure, new org.springframework.mock.web.MockHttpServletRequest())));
    }

    @Test
    void authenticationProviderRejectsDisabledAccountWithoutChangingDatabase() {
        var user = new User();
        user.setId(1); user.setEmail("disabled@example.invalid"); user.setIsActive(false);
        user.setPassword(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("Password123"));
        var users = mock(UserRepository.class);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        var details = new CustomUserDetailsService();
        ReflectionTestUtils.setField(details, "userRepository", users);
        var provider = new org.springframework.security.authentication.dao.DaoAuthenticationProvider(details);
        assertThrows(AccountStatusException.class, () -> provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(user.getEmail(), "Password123")));
        verify(users, never()).save(any());
    }

    @Test
    void redirectsRemainLocalEvenForExternalHostsAndMalformedUrls() {
        var cart = new com.group4.ecommerceplatform.controllers.client.ClientCartController();
        var login = new CustomAuthenticationSuccessHandler();
        for (String url : new String[]{"https://evil.invalid/products/1?a=b", "/products/1?a=b"}) {
            assertEquals("/products/1?a=b", ReflectionTestUtils.invokeMethod(cart, "extractSafeLocalPath", url));
            assertEquals("/products/1?a=b", ReflectionTestUtils.invokeMethod(login, "extractSafeRelativePath", url));
        }
        for (String url : new String[]{"https://evil.invalid//evil.invalid", "//evil.invalid", "javascript:alert(1)",
                "/\\evil.invalid", "/products\r\nLocation: https://evil.invalid"}) {
            assertNull(ReflectionTestUtils.invokeMethod(cart, "extractSafeLocalPath", url), url);
            assertNull(ReflectionTestUtils.invokeMethod(login, "extractSafeRelativePath", url), url);
        }
    }

    @Test
    void foreignOrderCannotBeCancelledDeletedOrDisplayedThroughMomoReturn() {
        var helper = mock(CurrentUserHelper.class);
        when(helper.getCurrentUserId()).thenReturn(1);
        var service = mock(com.group4.ecommerceplatform.services.client.OrderService.class);
        var order = new Order(); order.setId(4);
        when(service.findByOrderCode("OTHER")).thenReturn(order);
        when(service.getOrderDetail(4, 1)).thenThrow(new SecurityException("Other owner"));
        var orders = new com.group4.ecommerceplatform.controllers.client.ClientOrderController();
        var momo = new com.group4.ecommerceplatform.controllers.client.MomoPaymentController();
        for (Object controller : List.of(orders, momo)) {
            ReflectionTestUtils.setField(controller, "orderService", service);
            ReflectionTestUtils.setField(controller, "currentUserHelper", helper);
        }
        var session = new org.springframework.mock.web.MockHttpSession();
        // Spoofed legacy ID must be ignored even in direct controller calls.
        session.setAttribute("userId", 2);
        var flash = new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap();
        assertEquals("redirect:/orders", orders.cancelOrder(4, session, flash));
        assertEquals("redirect:/orders", orders.deleteOrder(4, session, flash));
        assertEquals("redirect:/orders", orders.viewOrderDetail(4, session, new org.springframework.ui.ExtendedModelMap()));
        assertEquals("redirect:/orders", momo.handleReturnUrl("OTHER", 0, null, session, new org.springframework.ui.ExtendedModelMap()));
        assertEquals("redirect:/orders", momo.showPaymentSuccess(4, session, new org.springframework.ui.ExtendedModelMap()));
        verify(service, never()).cancelOrder(any());
        verify(service, never()).deleteOrder(any());
    }
}
