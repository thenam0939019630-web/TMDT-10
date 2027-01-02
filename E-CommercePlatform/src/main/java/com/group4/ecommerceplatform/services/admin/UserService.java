package com.group4.ecommerceplatform.services.admin;

import com.group4.ecommerceplatform.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    Page<User> getUserList(String keyword, Pageable pageable);
    void toggleUserActive(Integer targetUserId, Integer currentAdminId);
    void toggleWithReason(Integer targetUserId,Integer adminId,String reason);
}
