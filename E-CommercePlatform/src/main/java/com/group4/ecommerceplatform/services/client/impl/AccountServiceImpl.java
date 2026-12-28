package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.dto.PasswordChangeDto;
import com.group4.ecommerceplatform.dto.ProfileUpdateDto;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.client.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

@Service
public class AccountServiceImpl implements AccountService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-.\\s]{8,20}$");

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public User getProfile(Integer userId) {
        if (userId == null || userId <= 0) {
            throw new NotFoundException("Không tìm thấy tài khoản người dùng");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản người dùng"));
    }

    @Override
    @Transactional
    public User updateProfile(Integer userId, ProfileUpdateDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Thông tin cập nhật không hợp lệ");
        }
        User user = getProfile(userId);

        String fullName = dto.getFullName() == null ? "" : dto.getFullName().trim();
        if (fullName.length() < 2) {
            throw new IllegalArgumentException("Họ và tên phải có ít nhất 2 ký tự");
        }
        if (fullName.length() > 255) {
            throw new IllegalArgumentException("Họ và tên không được vượt quá 255 ký tự");
        }

        String phone = dto.getPhone() == null ? null : dto.getPhone().trim();
        if (phone != null && phone.isEmpty()) {
            phone = null;
        }
        if (phone != null) {
            if (phone.length() > 20 || !PHONE_PATTERN.matcher(phone).matches()
                    || phone.chars().filter(Character::isDigit).count() < 8) {
                throw new IllegalArgumentException("Số điện thoại không hợp lệ (8–20 ký tự số)");
            }
        }

        String address = dto.getAddress() == null ? null : dto.getAddress().trim();
        if (address != null && address.isEmpty()) {
            address = null;
        }
        if (address != null && address.length() > 500) {
            throw new IllegalArgumentException("Địa chỉ giao hàng không được vượt quá 500 ký tự");
        }

        // Only update safe profile fields; email, role, isActive and password are never modified here.
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setAddress(address);
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public void changePassword(Integer userId, PasswordChangeDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Thông tin đổi mật khẩu không hợp lệ");
        }
        User user = getProfile(userId);

        String currentPassword = dto.getCurrentPassword();
        String newPassword = dto.getNewPassword();
        String confirmPassword = dto.getConfirmPassword();

        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại");
        }
        if (currentPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Mật khẩu hiện tại vượt quá giới hạn 72 byte của BCrypt");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự");
        }
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Mật khẩu mới vượt quá giới hạn 72 byte của BCrypt");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp với mật khẩu mới");
        }
        if (user.getPassword() == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
