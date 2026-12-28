package com.group4.ecommerceplatform.security;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Locale;
import java.util.Optional;

/**
 * Suy ra người dùng đang đăng nhập từ Spring Security Authentication / Principal.
 * Không tin userId hoặc senderId do client gửi lên.
 */
@Component
public class CurrentUserHelper {

    @Autowired
    private UserRepository userRepository;

    public Optional<User> getCurrentUser() {
        return resolveUser(SecurityContextHolder.getContext().getAuthentication());
    }

    public Optional<User> getCurrentUser(Principal principal) {
        if (principal instanceof Authentication auth) {
            return resolveUser(auth);
        }
        if (principal != null && principal.getName() != null && !principal.getName().isBlank()) {
            return userRepository.findByEmail(principal.getName().trim().toLowerCase(Locale.ROOT));
        }
        return Optional.empty();
    }

    public Integer getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isAuthenticated(auth)) {
            return null;
        }
        if (auth.getPrincipal() instanceof CustomUserDetails details) {
            return details.getId();
        }
        return resolveUser(auth).map(User::getId).orElse(null);
    }

    public boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return isAdmin(auth);
    }

    public boolean isAdmin(Principal principal) {
        if (principal instanceof Authentication auth) {
            return isAdmin(auth);
        }
        return getCurrentUser(principal)
                .map(u -> "ADMIN".equalsIgnoreCase(u.getRole()))
                .orElse(false);
    }

    private boolean isAdmin(Authentication auth) {
        if (!isAuthenticated(auth)) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private Optional<User> resolveUser(Authentication auth) {
        if (!isAuthenticated(auth)) {
            return Optional.empty();
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails details) {
            return userRepository.findById(details.getId());
        }
        String name = auth.getName();
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmail(name.trim().toLowerCase(Locale.ROOT));
    }

    private boolean isAuthenticated(Authentication auth) {
        return auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
    }
}
