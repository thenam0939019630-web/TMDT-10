package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.admin.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("adminUserService")
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<User> getUserList(String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return userRepository.findAll(pageable);
        }
        String q = keyword.trim();
        return userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(q, q, pageable);
    }

    @Override
    @Transactional
    public void toggleUserActive(Integer targetUserId, Integer currentAdminId) {
        if (currentAdminId == null) {
            throw new SecurityException("Không xác định được tài khoản quản trị đang đăng nhập");
        }
        if (targetUserId == null || targetUserId <= 0) {
            throw new NotFoundException("Không tìm thấy người dùng");
        }
        if (currentAdminId != null && targetUserId.equals(currentAdminId)) {
            throw new IllegalStateException("Không thể tự vô hiệu hóa tài khoản quản trị đang đăng nhập");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
        if ("STAFF".equals(user.getRole())) throw new IllegalStateException("Sử dụng Quản lý nhân viên");
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        userRepository.save(user);
    }
}
