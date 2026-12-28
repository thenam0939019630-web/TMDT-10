package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.MomoIPNRequest;
import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.OrderService;
import com.group4.ecommerceplatform.services.payment.MomoPaymentService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;


/**
 * Controller xử lý thanh toán MoMo
 */
@Controller
@RequestMapping("/payment/momo")
@Slf4j
public class MomoPaymentController {

    @Autowired
    private MomoPaymentService momoPaymentService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    /**
     * Endpoint để nhận IPN callback từ MoMo (server-to-server)
     * MoMo sẽ gọi endpoint này để thông báo kết quả thanh toán
     */
    @PostMapping("/notify")
    @ResponseBody
    public ResponseEntity<?> handleIPNCallback(@RequestBody MomoIPNRequest ipnRequest) {
        log.info("Received MoMo IPN callback for order: {}", ipnRequest.getOrderId());

        boolean success = momoPaymentService.handleIPNCallback(ipnRequest);

        if (success) {
            return ResponseEntity.ok().body("{\"status\": \"success\"}");
        } else {
            return ResponseEntity.badRequest().body("{\"status\": \"failed\"}");
        }
    }

    /**
     * Endpoint để nhận return URL từ MoMo (người dùng được redirect về)
     * Hiển thị kết quả thanh toán cho người dùng
     */
    @GetMapping("/return")
    public String handleReturnUrl(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) Integer resultCode,
            @RequestParam(required = false) String message,
            HttpSession session,
            Model model) {

        log.info("User returned from MoMo payment - orderId: {}, resultCode: {}", orderId, resultCode);

        Integer userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login";
        }
        Order order = orderId == null ? null : orderService.findByOrderCode(orderId);
        if (order == null) {
            model.addAttribute("error", "Không tìm thấy đơn hàng thanh toán");
            return "client/payment-failed";
        }
        try {
            order = orderService.getOrderDetail(order.getId(), userId);
            if ("PAID".equals(order.getPaymentStatus())) {
                return "redirect:/payment/momo/success?orderId=" + order.getId();
            }
            return "redirect:/orders/" + order.getId();
        } catch (RuntimeException ex) {
            return "redirect:/orders";
        }
    }

    /**
     * Endpoint hiển thị trang payment success
     * URL clean, có thể refresh hoặc share được
     */
    @GetMapping("/success")
    public String showPaymentSuccess(
            @RequestParam(required = false) Integer orderId,
            HttpSession session,
            Model model) {

        Integer userId = getCurrentUserId(session);

        if (orderId == null || userId == null) {
            return "redirect:/orders";
        }

        try {
            // Lấy thông tin order
            Order order = orderService.getOrderDetail(orderId, userId);

            if (!"MOMO".equals(order.getPaymentMethod()) || !"PAID".equals(order.getPaymentStatus())) {
                return "redirect:/orders/" + order.getId();
            }
            model.addAttribute("order", order);
            model.addAttribute("message", "Thanh toán thành công!");
            return "client/payment-success";

        } catch (Exception e) {
            log.error("Error loading payment success page: ", e);
            return "redirect:/orders";
        }
    }

    private Integer getCurrentUserId(HttpSession session) {
        return currentUserHelper.getCurrentUserId();
    }

}
