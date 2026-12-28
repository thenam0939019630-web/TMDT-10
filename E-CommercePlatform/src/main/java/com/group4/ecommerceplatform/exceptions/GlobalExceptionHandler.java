package com.group4.ecommerceplatform.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public Object handleNotFound(NotFoundException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Không tìm thấy tài nguyên"));
        }
        ModelAndView mv = new ModelAndView("error/404");
        mv.setStatus(HttpStatus.NOT_FOUND);
        mv.addObject("message", ex.getMessage());
        return mv;
    }

    @ExceptionHandler({AccessDeniedException.class, SecurityException.class})
    public Object handleForbidden(Exception ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Bạn không có quyền thực hiện thao tác này"));
        }
        ModelAndView mv = new ModelAndView("error/403");
        mv.setStatus(HttpStatus.FORBIDDEN);
        mv.addObject("message", "Bạn không có quyền truy cập tài nguyên này.");
        return mv;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Yêu cầu không hợp lệ"));
        }
        ModelAndView mv = new ModelAndView("error/500");
        mv.setStatus(HttpStatus.BAD_REQUEST);
        mv.addObject("message", "Yêu cầu không hợp lệ");
        return mv;
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneral(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.security.core.AuthenticationException authenticationException) {
            throw authenticationException;
        }
        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau"));
        }
        ModelAndView mv = new ModelAndView("error/500");
        mv.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        mv.addObject("message", "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau.");
        return mv;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return uri.startsWith("/api/")
                || uri.startsWith("/admin/messages/api/")
                || uri.startsWith("/reviews/")
                || uri.equals("/cart/count")
                || uri.equals("/cart/checkout/save-address")
                || uri.equals("/cart/checkout/apply-coupon")
                || uri.equals("/pc-builder/check-compatibility")
                || uri.equals("/pc-builder/save")
                || uri.equals("/pc-builder/add-to-cart")
                || uri.equals("/chat")
                || (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE));
    }
}
