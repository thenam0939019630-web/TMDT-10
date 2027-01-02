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
        order.setPaymentStatus(status);
        if ("PAID".equals(status) && order.getPaidAt() == null) {
            order.setPaidAt(LocalDateTime.now());
        }
        if (!"PAID".equals(status)) {
            order.setPaidAt(null);
        }
        orderRepository.save(order);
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
        if ("CANCELLED".equals(order.getShippingStatus()) || "CANCELLED".equals(order.getPaymentStatus())) {
            throw new IllegalStateException("Không thể chuyển trạng thái vận chuyển cho đơn hàng đã hủy");
        }
        if (("MOMO".equals(order.getPaymentMethod()) || order.isBankTransfer()) && !"PAID".equals(order.getPaymentStatus())) {
            throw new IllegalStateException("Đơn trả trước phải được thanh toán trước khi xử lý giao hàng");
        }
        switch (order.getShippingStatus()) {
            case "PENDING" -> order.setShippingStatus("PROCESSING");
            case "PROCESSING" -> order.setShippingStatus("PACKAGING");
            case "PACKAGING" -> order.setShippingStatus("DELIVERING");
            case "DELIVERING" -> order.setShippingStatus("DELIVERED");
            default -> {
                // DELIVERED giữ nguyên
            }
        }
        orderRepository.save(order);
    }
}
