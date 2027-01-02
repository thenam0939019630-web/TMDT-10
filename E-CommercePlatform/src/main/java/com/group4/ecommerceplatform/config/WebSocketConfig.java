package com.group4.ecommerceplatform.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.support.StaffSessions sessions;
    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.repositories.UserRepository users;

    @Override
    public void configureWebSocketTransport(org.springframework.web.socket.config.annotation.WebSocketTransportRegistration registry) {
        registry.addDecoratorFactory(sessions::track);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-chat")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null || accessor.getCommand() == null) {
                    return message;
                }

                StompCommand command = accessor.getCommand();
                if (command == StompCommand.CONNECT || command == StompCommand.SUBSCRIBE || command == StompCommand.SEND) {
                    if (!(accessor.getUser() instanceof Authentication auth)
                            || !auth.isAuthenticated()
                            || auth instanceof AnonymousAuthenticationToken) {
                        throw new AccessDeniedException("Yêu cầu đăng nhập để sử dụng chat realtime");
                    }

                    boolean staff = auth.getAuthorities().stream().anyMatch(a -> "ROLE_STAFF".equals(a.getAuthority()));
                    if (staff && (!(auth.getPrincipal() instanceof com.group4.ecommerceplatform.security.CustomUserDetails d)
                            || !users.existsByIdAndRoleAndIsActiveTrueAndSessionVersion(d.getId(),"STAFF",d.getSessionVersion()))) {
                        throw new AccessDeniedException("Phiên đã hết hạn");
                    }
                    boolean isAdmin = auth.getAuthorities().stream()
                            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
                    String destination = accessor.getDestination();

                    if (command == StompCommand.SUBSCRIBE) {
                        // Exact destinations also reject wildcard subscriptions and resolved user queues.
                        boolean allowed = (!staff && "/user/topic/messages".equals(destination))
                                || ((staff || isAdmin) && "/topic/support".equals(destination))
                                || (isAdmin && "/topic/admin/messages".equals(destination));
                        if (!allowed) {
                            throw new AccessDeniedException("Không được đăng ký kênh tin nhắn này");
                        }
                    }

                    if (command == StompCommand.SEND) {
                        // Never let clients publish directly to the broker, bypassing ChatController.
                        boolean allowed = !staff && "/app/chat.sendToAdmin".equals(destination)
                                || (isAdmin && "/app/chat.sendToUser".equals(destination));
                        if (!allowed) {
                            throw new AccessDeniedException("Không được gửi tin nhắn tới kênh này");
                        }
                    }
                }

                return message;
            }
        });
    }
}
