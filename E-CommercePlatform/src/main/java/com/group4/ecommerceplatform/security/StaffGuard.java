package com.group4.ecommerceplatform.security;

import com.group4.ecommerceplatform.repositories.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Reject stale staff sessions even after unlock. Restrict staff to the portal and its transports. */
public final class StaffGuard extends OncePerRequestFilter {
    private final UserRepository users;
    public StaffGuard(UserRepository users) { this.users = users; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"))) {
            if (!(auth.getPrincipal() instanceof CustomUserDetails d) ||
                    !users.existsByIdAndRoleAndIsActiveTrueAndSessionVersion(d.getId(), "STAFF", d.getSessionVersion())) {
                if (request.getSession(false) != null) request.getSession().invalidate();
                SecurityContextHolder.clearContext();
                if (request.getRequestURI().equals("/auth/login")) response.sendRedirect("/auth/login");
                else response.setStatus(403);
                return;
            }
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (path.equals("/") || path.equals("/auth/login")) {
                response.sendRedirect("/staff/messages");
                return;
            }
            if (!path.startsWith("/staff/") && !path.equals("/ws-chat") && !path.startsWith("/ws-chat/") &&
                    !path.startsWith("/css/") && !path.startsWith("/js/") &&
                    !path.startsWith("/images/") && !path.equals("/favicon.ico") && !path.equals("/auth/logout")) {
                response.setStatus(403);
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
