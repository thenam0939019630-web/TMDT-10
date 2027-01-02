package com.group4.ecommerceplatform.support;

import com.group4.ecommerceplatform.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class StaffController {
    private final StaffService staff;

    @GetMapping("/admin/staff")
    String directory() { return "admin/pages/staff"; }

    @GetMapping("/staff/messages")
    String portal() { return "staff/messages"; }

    @GetMapping("/admin/staff/api")
    @ResponseBody Object list(@RequestParam(defaultValue="") String q, @RequestParam(defaultValue="") String state,
                              @RequestParam(defaultValue="0") int page) { return staff.list(q,state,page); }

    @GetMapping("/admin/staff/api/{id}")
    @ResponseBody Object history(@PathVariable int id) { return staff.history(id); }

    @PostMapping("/admin/staff/api/save")
    @ResponseBody void save(@Valid @ModelAttribute StaffService.Profile profile, BindingResult errors,
                            @RequestParam(required=false) Integer id, @RequestParam(required=false) String password) {
        if (errors.hasErrors()) throw new IllegalArgumentException("Kiểm tra lại họ tên, email và số điện thoại.");
        staff.save(id,profile,password);
    }

    @PostMapping("/admin/staff/api/{id}/active")
    @ResponseBody void active(@PathVariable int id,@RequestParam boolean active,@AuthenticationPrincipal CustomUserDetails actor) {
        staff.active(id,active,actor.getId());
    }

    @PostMapping("/admin/staff/api/{id}/password")
    @ResponseBody void reset(@PathVariable int id,@RequestParam String current,@RequestParam String next,
                             @AuthenticationPrincipal CustomUserDetails actor) { staff.password(id,current,next,actor); }

    @PostMapping("/staff/password")
    @ResponseBody void change(@RequestParam String current,@RequestParam String next,@AuthenticationPrincipal CustomUserDetails actor,
                              jakarta.servlet.http.HttpSession session) {
        staff.password(actor.getId(),current,next,actor);
        session.invalidate();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @ExceptionHandler({IllegalArgumentException.class,DataIntegrityViolationException.class})
    ResponseEntity<?> invalid(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of("error",ex instanceof DataIntegrityViolationException
                ? "Email trùng hoặc thông tin không hợp lệ." : ex.getMessage()));
    }
}
