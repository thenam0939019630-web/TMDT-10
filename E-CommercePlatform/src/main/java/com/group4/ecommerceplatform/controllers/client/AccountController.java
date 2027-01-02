package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.PasswordChangeDto;
import com.group4.ecommerceplatform.dto.ProfileUpdateDto;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.services.client.AccountService;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
public class AccountController {

    @Autowired
    private AccountService accountService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @Autowired
    private SecurityContextRepository securityContextRepository;

    @InitBinder("profileForm")
    void initProfileBinder(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "phone", "address");
    }

    @InitBinder("passwordForm")
    void initPasswordBinder(WebDataBinder binder) {
        binder.setAllowedFields("currentPassword", "newPassword", "confirmPassword");
    }

    @GetMapping("/profile")
    public String showProfile(Model model) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        User user = accountService.getProfile(userId);
        model.addAttribute("accountUser", profileSnapshot(user));

        if (!model.containsAttribute("profileForm")) {
            ProfileUpdateDto form = new ProfileUpdateDto();
            form.setFullName(user.getFullName());
            form.setPhone(user.getPhone());
            form.setAddress(user.getAddress());
            model.addAttribute("profileForm", form);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeDto());
        }

        return "client/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @ModelAttribute("profileForm") ProfileUpdateDto profileForm,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            User updated = accountService.updateProfile(userId, profileForm);
            refreshSessionAndPrincipal(request, response, updated);
            redirectAttributes.addFlashAttribute("profileSuccess", "Đã cập nhật hồ sơ cá nhân và địa chỉ giao hàng thành công!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("profileError", ex.getMessage());
            redirectAttributes.addFlashAttribute("profileForm", profileForm);
        }

        return "redirect:/account/profile";
    }

    @PostMapping("/change-password")
    public String changePassword(
            @ModelAttribute("passwordForm") PasswordChangeDto passwordForm,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            accountService.changePassword(userId, passwordForm);
            User refreshed = accountService.getProfile(userId);
            refreshSessionAndPrincipal(request, response, refreshed);
            redirectAttributes.addFlashAttribute("passwordSuccess", "Đổi mật khẩu thành công!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("passwordError", ex.getMessage());
        } finally {
            passwordForm.setCurrentPassword(null);
            passwordForm.setNewPassword(null);
            passwordForm.setConfirmPassword(null);
        }

        return "redirect:/account/profile#security";
    }

    private void refreshSessionAndPrincipal(HttpServletRequest request, HttpServletResponse response, User updated) {
        HttpSession session = request.getSession();
        User snapshot = profileSnapshot(updated);
        session.setAttribute("user", snapshot);
        session.setAttribute("userId", updated.getId());
        session.setAttribute("userName", updated.getFullName());
        session.setAttribute("userEmail", updated.getEmail());
        session.setAttribute("userRole", updated.getRole());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            CustomUserDetails newDetails = new CustomUserDetails(snapshot);
            UsernamePasswordAuthenticationToken newAuth = new UsernamePasswordAuthenticationToken(
                    newDetails, null, auth.getAuthorities());
            newAuth.setDetails(auth.getDetails());
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(newAuth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);
        }
    }

    // Detached view/session data: never clear a managed entity's password.
    private User profileSnapshot(User user) {
        User snapshot = new User();
        snapshot.setId(user.getId());
        snapshot.setFullName(user.getFullName());
        snapshot.setEmail(user.getEmail());
        snapshot.setPhone(user.getPhone());
        snapshot.setAddress(user.getAddress());
        snapshot.setRole(user.getRole());
        snapshot.setIsActive(user.getIsActive());
        snapshot.setSessionVersion(user.getSessionVersion());
        return snapshot;
    }
}
