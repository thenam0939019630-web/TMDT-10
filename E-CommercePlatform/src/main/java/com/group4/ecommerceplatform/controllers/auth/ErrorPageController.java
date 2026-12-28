package com.group4.ecommerceplatform.controllers.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class ErrorPageController {

    @RequestMapping("/error/403")
    public String accessDenied(HttpServletRequest request, Model model) {
        Object msg = request.getAttribute("errorMessage");
        model.addAttribute("message", msg != null ? msg.toString() : "Bạn không có quyền truy cập trang này.");
        return "error/403";
    }
}
