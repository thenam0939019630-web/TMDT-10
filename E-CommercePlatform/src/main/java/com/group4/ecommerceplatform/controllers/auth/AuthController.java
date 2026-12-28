package com.group4.ecommerceplatform.controllers.auth;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.auth.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {

    @InitBinder("user")
    public void bindRegistrationFields(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "email", "password", "phone", "address");
    }

    @Autowired
    private AuthService authService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping("/login")
    public String showLoginPage(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            HttpSession session,
            Model model) {

        if (currentUserHelper.getCurrentUserId() != null) {
            return currentUserHelper.isAdmin() ? "redirect:/admin/dashboard" : "redirect:/products";
        }

        if (error != null && !model.containsAttribute("error")) {
            Object sessionError = session.getAttribute("AUTH_LOGIN_ERROR");
            if (sessionError != null) {
                model.addAttribute("error", sessionError.toString());
                session.removeAttribute("AUTH_LOGIN_ERROR");
            } else {
                model.addAttribute("error", "Email hoặc mật khẩu không đúng");
            }
        }

        if (logout != null && !model.containsAttribute("success")) {
            model.addAttribute("success", "Đăng xuất thành công");
        }

        model.addAttribute("title", "Login");
        return "auth/login";
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        if (currentUserHelper.getCurrentUserId() != null) {
            return currentUserHelper.isAdmin() ? "redirect:/admin/dashboard" : "redirect:/products";
        }
        if (!model.containsAttribute("user")) {
            model.addAttribute("user", new User());
        }
        model.addAttribute("title", "Register");
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute User user,
                          @RequestParam String confirmPassword,
                          RedirectAttributes redirectAttributes) {
        try {
            if (user.getPassword() == null || !user.getPassword().equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "Mật khẩu không khớp");
                user.setPassword(null);
                redirectAttributes.addFlashAttribute("user", user);
                return "redirect:/auth/register";
            }

            user.setRole("USER");
            user.setIsActive(true);

            authService.register(user);
            redirectAttributes.addFlashAttribute("success", "Đăng ký thành công! Vui lòng đăng nhập.");
            return "redirect:/auth/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            user.setPassword(null);
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/auth/register";
        }
    }
}
