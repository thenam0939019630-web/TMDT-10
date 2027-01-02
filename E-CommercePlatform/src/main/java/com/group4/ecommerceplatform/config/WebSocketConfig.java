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
    private com.group4.ecommerceplatform.repositories.UserRepository users;
    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.security.SocketRevocation socketRevocation;
    @Override
    public void configureWebSocketTransport(org.springframework.web.socket.config.annotation.WebSocketTransportRegistration registration){
        registration.addDecoratorFactory(sessions::track);
        registration.addDecoratorFactory(delegate->new org.springframework.web.socket.handler.WebSocketHandlerDecorator(delegate){
            @Override public void afterConnectionEstablished(org.springframework.web.socket.WebSocketSession session)throws Exception {
                if(socketRevocation.register(session))super.afterConnectionEstablished(session);
            }
            @Override public void afterConnectionClosed(org.springframework.web.socket.WebSocketSession session,org.springframework.web.socket.CloseStatus status)throws Exception {
                socketRevocation.remove(session);super.afterConnectionClosed(session,status);
            }
        });
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.support.StaffSessions sessions;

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

                    boolean staff = auth.getAuthorities().stream().anyMatch(x -> "ROLE_STAFF".equals(x.getAuthority()));
                    if (users != null && auth.getPrincipal() instanceof com.group4.ecommerceplatform.security.CustomUserDetails d
                            && users.findById(d.getId()).filter(u -> Boolean.TRUE.equals(u.getIsActive())
                            && u.getSessionVersion() == d.getSessionVersion()
                            && d.getRole().equalsIgnoreCase(u.getRole())).isEmpty()) {
                        throw new AccessDeniedException("Phiên đăng nhập đã hết hiệu lực");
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
