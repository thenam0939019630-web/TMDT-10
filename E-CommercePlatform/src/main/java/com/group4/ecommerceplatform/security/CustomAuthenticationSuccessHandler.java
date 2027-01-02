package com.group4.ecommerceplatform.security;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.client.CartService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    @Qualifier("clientCartService")
    private CartService cartService;

    private final HttpSessionRequestCache requestCache = new HttpSessionRequestCache();

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        HttpSession session = request.getSession(true);
        User user = resolveUser(authentication);

        if (user != null && "STAFF".equals(user.getRole())) {
            requestCache.removeRequest(request, response);
            response.sendRedirect("/staff/messages");
            return;
        }
        if (user != null) {
            session.setAttribute("user", user);
            session.setAttribute("userId", user.getId());
            session.setAttribute("userName", user.getFullName());
            session.setAttribute("userEmail", user.getEmail());
            session.setAttribute("userRole", user.getRole());

            int cartCount = cartService.getCartItemCount(user.getId());
            session.setAttribute("cartItemCount", cartCount);
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (isAdmin) {
            requestCache.removeRequest(request, response);
            response.sendRedirect("/admin/dashboard");
            return;
        }

        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null && "GET".equalsIgnoreCase(savedRequest.getMethod())) {
            String targetPath = extractSafeRelativePath(savedRequest.getRedirectUrl());
            if (targetPath != null
                    && !targetPath.startsWith("/admin")
                    && !targetPath.startsWith("/staff")
                    && !targetPath.startsWith("/api/")
                    && !targetPath.startsWith("/error")
                    && !targetPath.startsWith("/auth/")) {
                requestCache.removeRequest(request, response);
                response.sendRedirect(targetPath);
                return;
            }
        }

        requestCache.removeRequest(request, response);
        response.sendRedirect("/products");
    }

    private User resolveUser(Authentication authentication) {
        if (authentication.getPrincipal() instanceof CustomUserDetails details) {
            return userRepository.findById(details.getId()).orElse(null);
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private String extractSafeRelativePath(String redirectUrl) {
        if (redirectUrl == null || redirectUrl.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(redirectUrl);
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//")) {
                return null;
            }
            return uri.getRawQuery() != null ? path + "?" + uri.getRawQuery() : path;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
