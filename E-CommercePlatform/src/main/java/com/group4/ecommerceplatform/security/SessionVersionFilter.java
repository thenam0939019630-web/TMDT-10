package com.group4.ecommerceplatform.security;

import com.group4.ecommerceplatform.repositories.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class SessionVersionFilter extends OncePerRequestFilter {
    private final UserRepository users;
    public SessionVersionFilter(UserRepository users) { this.users = users; }
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails d && !"STAFF".equals(d.getRole())) {
            boolean valid = users.findById(d.getId()).filter(u -> Boolean.TRUE.equals(u.getIsActive())
                    && u.getSessionVersion() == d.getSessionVersion()
                    && d.getRole().equalsIgnoreCase(u.getRole())).isPresent();
            if (!valid) {
                SecurityContextHolder.clearContext();
                var session = req.getSession(false);
                if (session != null) session.invalidate();
                res.sendRedirect(req.getContextPath() + "/auth/login?expired=true");
                return;
            }
        }
        chain.doFilter(req,res);
    }
}
