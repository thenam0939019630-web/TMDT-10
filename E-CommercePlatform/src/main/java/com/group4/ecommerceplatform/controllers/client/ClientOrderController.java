package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/orders")
public class ClientOrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CurrentUserHelper currentUserHelper;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    /**
     * Hiển thị danh sách đơn hàng của user
     */
    @GetMapping
    public String viewOrders(
            @RequestParam(required = false) String success,
            @RequestParam(required = false) String orderCode,
            @RequestParam(defaultValue="1") int page,
            HttpSession session,
            Model model) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        int requested=Math.max(1,page);
        var orders=orderService.pageOrders(userId,org.springframework.data.domain.PageRequest.of(0,10));
        int safe=Math.min(requested,Math.max(1,orders.getTotalPages()));
        if(safe>1)orders=orderService.pageOrders(userId,org.springframework.data.domain.PageRequest.of(safe-1,10));
        model.addAttribute("orders",orders.getContent());
        model.addAttribute("currentPage",safe); model.addAttribute("totalPages",orders.getTotalPages());

        // Handle success message from CASH order (URL parameters)
        if ("true".equals(success) && orderCode != null && !model.containsAttribute("successMessage")) {
            model.addAttribute("successMessage", "Đặt hàng thành công!");
            model.addAttribute("orderCode", orderCode);
        }

        // Flash attributes from redirectAttributes (like cancel success) will be automatically added to model

        return "client/orders";
    }

    /**
     * Xem chi tiết một đơn hàng
     */
    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable Integer id, HttpSession session, Model model) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            Order order = orderService.getOrderDetail(id, userId);
            model.addAttribute("order", order);
            model.addAttribute("history", jdbc == null ? java.util.List.of() : jdbc.queryForList("select * from order_status_history where order_id=? order by id desc",id));

            // Kiểm tra xem có message từ payment success không
            String paymentSuccessMessage = (String) session.getAttribute("paymentSuccessMessage");
            if (paymentSuccessMessage != null) {
                model.addAttribute("successMessage", paymentSuccessMessage);
                session.removeAttribute("paymentSuccessMessage");
            }

            return "client/order-detail";
        } catch (RuntimeException e) {
            return "redirect:/orders";
        }
    }

    /**
     * Hủy đơn hàng
     */
    @PostMapping("/{id}/cancel")
    public String cancelOrder(
            @PathVariable Integer id,
            @RequestParam(defaultValue="Khách hàng yêu cầu hủy") String reason,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            // Kiểm tra đơn hàng có thuộc về user này không
            Order order = orderService.getOrderDetail(id, userId);

            // Chỉ cho phép hủy đơn hàng đang chờ thanh toán
            if ((order.isBankTransfer() || ("COD".equals(order.getPaymentMethod()) && "PENDING".equals(order.getShippingStatus()))) && order.canCancelBeforeShipping()) {
                boolean refund=order.isBankTransfer() && "PAID".equals(order.getPaymentStatus());
                orderService.customerCancel(id,userId,reason);
                redirectAttributes.addFlashAttribute("successMessage", refund ? "Đã hủy đơn và ghi nhận yêu cầu hoàn tiền." : "Đã hủy đơn hàng thành công");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy đơn hàng này");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy đơn hàng này.");
        }

        return "redirect:/orders";
    }

    public String cancelOrder(Integer id, HttpSession session, RedirectAttributes redirectAttributes) {
        return cancelOrder(id, "Khách hàng yêu cầu hủy", session, redirectAttributes);
    }

    /**
     * Xác nhận đã nhận hàng
     */
    @PostMapping("/{id}/confirm-received")
    public String confirmReceived(
            @PathVariable Integer id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            orderService.confirmReceived(id, userId);
            redirectAttributes.addFlashAttribute("successMessage", "Xác nhận đã nhận hàng thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra: " + e.getMessage());
        }

        return "redirect:/orders/" + id;
    }

    /**
     * Xóa đơn hàng đã hủy
     */
    @PostMapping("/{id}/delete")
    public String deleteOrder(
            @PathVariable Integer id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            // Kiểm tra đơn hàng có thuộc về user này không
            Order order = orderService.getOrderDetail(id, userId);

            // Chỉ cho phép xóa đơn hàng đã bị hủy
            if ("CANCELLED".equals(order.getPaymentStatus())) {
                orderService.deleteOrder(id);
                redirectAttributes.addFlashAttribute("successMessage", "Đã ẩn đơn hàng khỏi danh sách");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Chỉ có thể xóa đơn hàng đã bị hủy");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra: " + e.getMessage());
        }

        return "redirect:/orders";
    }

    private Integer getCurrentUserId(HttpSession session) {
        return currentUserHelper.getCurrentUserId();
    }
}
