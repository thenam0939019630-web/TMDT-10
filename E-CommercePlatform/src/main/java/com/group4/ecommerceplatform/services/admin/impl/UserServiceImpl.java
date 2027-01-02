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
    @Autowired private org.springframework.context.ApplicationEventPublisher events;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Override
    @Transactional(readOnly = true)
    public Page<User> getUserList(String keyword, Pageable pageable) {
        return userRepository.nonStaff(keyword == null ? "" : keyword.strip(),pageable);
    }

    @Override
    @Transactional
    public void toggleUserActive(Integer targetUserId, Integer currentAdminId) {
        toggleWithReason(targetUserId,currentAdminId,"Quản trị thay đổi trạng thái");
    }
    @Override @Transactional
    public void toggleWithReason(Integer targetUserId,Integer currentAdminId,String reason){
        if(reason==null||reason.isBlank()||reason.length()>500)throw new IllegalArgumentException("Vui lòng nhập lý do");
        if (currentAdminId == null) {
            throw new SecurityException("Không xác định được tài khoản quản trị đang đăng nhập");
        }
        if (targetUserId == null || targetUserId <= 0) {
            throw new NotFoundException("Không tìm thấy người dùng");
        }
        if (currentAdminId != null && targetUserId.equals(currentAdminId)) {
            throw new IllegalStateException("Không thể tự vô hiệu hóa tài khoản quản trị đang đăng nhập");
        }
        User user = userRepository.findByIdForUpdate(targetUserId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
        if ("STAFF".equals(user.getRole())) throw new IllegalStateException("Sử dụng Quản lý nhân viên");
        user.setSessionVersion(Math.addExact(user.getSessionVersion(), 1));
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        userRepository.save(user);
        if(jdbc!=null)jdbc.update("insert into account_status_history(user_id,actor_id,is_active,reason,created_at) values(?,?,?,?,CURRENT_TIMESTAMP)",targetUserId,currentAdminId,user.getIsActive(),reason.trim());
        if(events!=null)events.publishEvent(new com.group4.ecommerceplatform.security.SocketRevocation.AccountChanged(user.getId()));
    }
}
