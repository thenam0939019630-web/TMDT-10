package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.admin.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class UserController {

    @Autowired
    @Qualifier("adminUserService")
    private UserService userService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping
    public String getUserList(
            Model model,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {

        String trimmed = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Pageable pageable = PageRequest.of(0, safeSize, Sort.by(Sort.Direction.DESC, "id"));
        Page<User> userPage = userService.getUserList(trimmed, pageable);
        safePage = Math.min(safePage, Math.max(1, userPage.getTotalPages()));
        if (safePage > 1) {
            userPage = userService.getUserList(trimmed, PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "id")));
        }

        model.addAttribute("title", "Quản lý người dùng");
        model.addAttribute("userList", userPage.getContent());
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("totalItems", userPage.getTotalElements());
        model.addAttribute("keyword", trimmed);
        model.addAttribute("size", safeSize);
        model.addAttribute("currentAdminId", currentUserHelper.getCurrentUserId());
        return "admin/pages/user-list";
    }

    @PostMapping("/toggle/{id}")
    public String toggleUserStatus(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            userService.toggleUserActive(id, currentUserHelper.getCurrentUserId());
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái tài khoản người dùng");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/users";
    }
}
