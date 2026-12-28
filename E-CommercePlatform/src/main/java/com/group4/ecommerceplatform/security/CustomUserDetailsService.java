package com.group4.ecommerceplatform.security;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        if (email == null || email.trim().isEmpty()) {
            throw new UsernameNotFoundException("Email không được để trống");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Email hoặc mật khẩu không đúng"));

        // Chỉ chấp nhận mật khẩu đã băm BCrypt (không chấp nhận plaintext)
        String stored = user.getPassword();
        if (stored == null || !(stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$"))) {
            throw new UsernameNotFoundException("Tài khoản chưa được nâng cấp mật khẩu bảo mật");
        }

        return new CustomUserDetails(user);
    }
}
