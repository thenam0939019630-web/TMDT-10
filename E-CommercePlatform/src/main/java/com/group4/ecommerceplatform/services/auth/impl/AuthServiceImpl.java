package com.group4.ecommerceplatform.services.auth.impl;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.auth.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired(required = false)
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    @Override
    public User login(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống");
        }

        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new NotFoundException("Email hoặc mật khẩu không đúng"));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new RuntimeException("Tài khoản đã bị vô hiệu hóa");
        }

        String storedPassword = user.getPassword();
        boolean matched = isBcryptHash(storedPassword) && passwordEncoder.matches(password, storedPassword);

        if (!matched) {
            throw new RuntimeException("Email hoặc mật khẩu không đúng");
        }

        return user;
    }

    @Override
    public User register(User user) {
        return userRepository.save(prepareRegistration(user));
    }

    public User prepareRegistration(User user) {
        if (user != null && user.getId() != null) {
            throw new IllegalArgumentException("Đăng ký không được chỉ định ID người dùng");
        }
        validateUserForRegistration(user);

        String normalizedEmail = user.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new RuntimeException("Email đã được sử dụng");
        }

        user.setEmail(normalizedEmail);
        if (user.getIsActive() == null) {
            user.setIsActive(true);
        }
        user.setRole("USER");
        user.setIsActive(true);

        // Băm mật khẩu bằng BCrypt trước khi lưu xuống DB
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return user;
    }

    @Override
    public User findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống");
        }
        return userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
    }

    private boolean isBcryptHash(String value) {
        return value != null && (value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$"));
    }

    private void validateUserForRegistration(User user) {
        if (user == null) {
            throw new IllegalArgumentException("Thông tin người dùng không được để trống");
        }

        if (user.getFullName() == null || user.getFullName().trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống");
        }
        if (user.getFullName().trim().length() < 2) {
            throw new IllegalArgumentException("Họ tên phải có ít nhất 2 ký tự");
        }
        if (user.getFullName().length() > 255) {
            throw new IllegalArgumentException("Họ tên không được vượt quá 255 ký tự");
        }

        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống");
        }
        if (!EMAIL_PATTERN.matcher(user.getEmail().trim()).matches()) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }
        if (user.getEmail().length() > 255) {
            throw new IllegalArgumentException("Email không được vượt quá 255 ký tự");
        }

        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống");
        }
        if (user.getPassword().length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự");
        }
        if (user.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Mật khẩu không được vượt quá 72 byte UTF-8");
        }
        if (!user.getPassword().matches(".*[A-Za-z].*")) {
            throw new IllegalArgumentException("Mật khẩu phải chứa ít nhất một chữ cái");
        }
    }
}
