package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.entities.User;

import java.math.BigDecimal;
import java.util.List;

public interface OrderService {
    Order createOrderFromCart(User user, String orderCode, List<CartProduct> cartItems,
                              BigDecimal cartTotal, String paymentMethod, String address,
                              String phone, String note, String couponCode);
    default Order createOrderFromCart(User user, String orderCode, List<CartProduct> cartItems,
                                      BigDecimal cartTotal, String paymentMethod, String address, String phone, String note) {
        return createOrderFromCart(user, orderCode, cartItems, cartTotal, paymentMethod, address, phone, note, null);
    }
    default Order createOrderFromCart(User user, String orderCode, List<CartProduct> cartItems,
                                      BigDecimal cartTotal, String paymentMethod, String address) {
        return createOrderFromCart(user, orderCode, cartItems, cartTotal, paymentMethod, address,
                user != null ? user.getPhone() : null, null, null);
    }
    Order checkoutTransfer(User user, String orderCode, List<CartProduct> items, BigDecimal total,
                           String address, String phone, String note, String coupon);

    User findUserById(Integer userId);
    List<Order> getOrdersByUserId(Integer userId);
    org.springframework.data.domain.Page<Order> pageOrders(Integer userId,org.springframework.data.domain.Pageable pageable);
    Order getOrderDetail(Integer orderId, Integer userId);
    Order findByOrderCode(String orderCode);
    void cancelOrder(Integer orderId);
    void cancelOrderWithReason(Integer orderId, String reason);
    void customerCancel(Integer orderId,Integer userId,String reason);

    boolean cancelOwnOrder(Integer orderId, Integer customerId);
    void deleteOrder(Integer orderId);
    void confirmReceived(Integer orderId, Integer userId);
}