package com.group4.ecommerceplatform.support;

import com.group4.ecommerceplatform.security.CustomUserDetails;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;

@Component
public class StaffSessions {
    public record Revoked(int id) {}
    private final Set<WebSocketSession> sockets = ConcurrentHashMap.newKeySet();

    public WebSocketHandler track(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                if (staff(session) != null) sockets.add(session);
                try { super.afterConnectionEstablished(session); }
                catch (Exception e) { sockets.remove(session); throw e; }
            }
            @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
                sockets.remove(session);
                super.afterConnectionClosed(session, status);
            }
        };
    }

    private CustomUserDetails staff(WebSocketSession session) {
        return session.getPrincipal() instanceof Authentication auth &&
                auth.getPrincipal() instanceof CustomUserDetails d && "STAFF".equals(d.getRole()) ? d : null;
    }

    @TransactionalEventListener
    public void disconnect(Revoked event) {
        for (var socket : sockets) {
            var d = staff(socket);
            if (d != null && d.getId() == event.id()) {
                try { socket.close(CloseStatus.POLICY_VIOLATION); }
                catch (IOException ignored) { /* Inbound frames still require a valid session version. */ }
                sockets.remove(socket);
            }
        }
    }
}
