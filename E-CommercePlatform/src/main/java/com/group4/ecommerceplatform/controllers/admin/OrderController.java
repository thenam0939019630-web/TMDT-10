package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.entities.TransactionHistory;
import com.group4.ecommerceplatform.repositories.TransactionHistoryRepository;
import com.group4.ecommerceplatform.services.admin.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/orders")
public class OrderController {

    @Autowired
    @Qualifier("adminOrderService")
    private OrderService orderService;

    @Autowired
    private TransactionHistoryRepository transactionHistoryRepository;

    @GetMapping
    public String getOrderList(Model model,
                               @RequestParam(value = "keyword", required = false) String keyword,
                               @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                               @RequestParam(value = "size", required = false, defaultValue = "10") int size) {
        String trimmed = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Pageable pageable = PageRequest.of(0, safeSize);
        Page<Order> orderPage = orderService.getOrderList(trimmed, pageable);
        safePage = Math.min(safePage, Math.max(1, orderPage.getTotalPages()));
        if (safePage > 1) {
            orderPage = orderService.getOrderList(trimmed, PageRequest.of(safePage - 1, safeSize));
        }

        model.addAttribute("title", "Quản lý đơn hàng");
        model.addAttribute("orderList", orderPage.getContent());
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalItems", orderPage.getTotalElements());
        model.addAttribute("keyword", trimmed);
        model.addAttribute("size", safeSize);
        return "admin/pages/order-list";
    }

    @GetMapping("/detail/{id}")
    public String getOrderDetail(@PathVariable("id") Integer id, Model model) {
        Order order = orderService.getOrderById(id);
        List<TransactionHistory> transactions = transactionHistoryRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        model.addAttribute("title", "Chi tiết đơn hàng " + order.getOrderCode());
        model.addAttribute("order", order);
        model.addAttribute("transactions", transactions);
        return "admin/pages/order-detail";
    }

    // Chỉ áp dụng cho đơn COD
    @PostMapping("/change-status/{id}/{status}")
    public String updateStatus(@PathVariable("id") Integer id,
                               @PathVariable("status") String status,
                               @RequestParam(value = "fromDetail", required = false, defaultValue = "false") boolean fromDetail,
                               RedirectAttributes redirectAttributes) {
        try {
            orderService.changeCodePaymentStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái thanh toán đơn COD");
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return fromDetail ? "redirect:/admin/orders/detail/" + id : "redirect:/admin/orders";
    }

    @PostMapping("/to-next-handle-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Integer id,
                                    @RequestParam(value = "fromDetail", required = false, defaultValue = "false") boolean fromDetail,
                                    RedirectAttributes redirectAttributes) {
        try {
            orderService.changeToNextHandleStatus(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã chuyển trạng thái xử lý đơn hàng");
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return fromDetail ? "redirect:/admin/orders/detail/" + id : "redirect:/admin/orders";
    }
}
