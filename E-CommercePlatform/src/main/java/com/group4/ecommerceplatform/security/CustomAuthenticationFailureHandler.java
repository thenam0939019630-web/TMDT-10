package com.group4.ecommerceplatform.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        String message = "Email hoặc mật khẩu không đúng";
        if (exception instanceof DisabledException || exception instanceof LockedException) {
            message = "Tài khoản đã bị vô hiệu hóa";
        }
        request.getSession(true).setAttribute("AUTH_LOGIN_ERROR", message);
        response.sendRedirect("/auth/login?error=true");
    }
}
