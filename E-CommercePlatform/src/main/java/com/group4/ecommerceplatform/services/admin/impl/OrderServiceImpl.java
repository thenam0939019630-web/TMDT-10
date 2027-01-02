package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import com.group4.ecommerceplatform.services.admin.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service("adminOrderService")
public class OrderServiceImpl implements OrderService {
    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.services.BusinessAudit businessAudit;

    private Order lockOrder(Integer orderId) {
        if (orderId == null || orderId <= 0) {
            throw new NotFoundException("Không tìm thấy đơn hàng");
        }
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    }

    @Autowired
    private OrderRepository orderRepository;

    @Override
    @Transactional
    public void changeCodePaymentStatus(Integer orderId, String status) {
        if (status == null || !Set.of("PAID", "UNPAID", "PENDING").contains(status)) {
            throw new IllegalArgumentException("Trạng thái thanh toán COD không hợp lệ");
        }
        Order order = lockOrder(orderId);
        if (!"COD".equals(order.getPaymentMethod())) {
            throw new IllegalArgumentException("Chỉ có thể cập nhật trạng thái thanh toán cho đơn COD");
        }
        if ("CANCELLED".equals(order.getPaymentStatus()) || "CANCELLED".equals(order.getShippingStatus())) {
            throw new IllegalStateException("Không thể cập nhật thanh toán cho đơn hàng đã hủy");
        }
        if ("PAID".equals(order.getPaymentStatus()) && !"PAID".equals(status)) throw new IllegalStateException("Không được đảo ngược thanh toán đã xác nhận");
        if (status.equals(order.getPaymentStatus())) return;
        order.setPaymentStatus(status);
        if ("PAID".equals(status) && order.getPaidAt() == null) {
            order.setPaidAt(LocalDateTime.now());
        }
        if (!"PAID".equals(status)) {
            order.setPaidAt(null);
        }
        orderRepository.save(order);
        if (businessAudit != null) businessAudit.order(order, "PAYMENT_UPDATED", null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getOrderList(String keyword, Pageable pageable) {
        return orderRepository.findByOrderCodeContainingOrderByCreatedAtDesc(keyword == null ? "" : keyword.trim(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Order getOrderById(Integer orderId) {
        if (orderId == null || orderId <= 0) {
            throw new NotFoundException("Không tìm thấy đơn hàng");
        }
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    }

    @Override
    @Transactional
    public void changeToNextHandleStatus(Integer orderId) {
        Order order = lockOrder(orderId);
        if (order.isLegacyPayment()) throw new IllegalStateException("Đơn phương thức cũ chỉ lưu lịch sử");
        if ("CANCELLED".equals(order.getShippingStatus()) || "CANCELLED".equals(order.getPaymentStatus())) {
            throw new IllegalStateException("Không thể chuyển trạng thái vận chuyển cho đơn hàng đã hủy");
        }
        if (!"COD".equals(order.getPaymentMethod()) && !"PAID".equals(order.getPaymentStatus())) {
            throw new IllegalStateException("Đơn thanh toán trước phải được xác nhận trước khi xử lý giao hàng");
        }
        switch (order.getShippingStatus()) {
            case "PENDING" -> order.setShippingStatus("PROCESSING");
            case "PROCESSING" -> order.setShippingStatus("PACKAGING");
            case "PACKAGING" -> order.setShippingStatus("DELIVERING");
            case "DELIVERING" -> {
                if (!"PAID".equals(order.getPaymentStatus())) throw new IllegalStateException("Cần xác nhận thanh toán trước khi hoàn tất giao hàng");
                order.setShippingStatus("DELIVERED");
                order.setCompletedAt(LocalDateTime.now());
            }
            default -> {
                return;
            }
        }
        orderRepository.save(order);
        if (businessAudit != null) businessAudit.order(order, "SHIPPING_UPDATED", null);
    }
}
