package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutCoordinator {
    private final UserRepository users;
    private final OrderRepository orders;
    private final CartService cart;
    private final OrderService service;
    @org.springframework.beans.factory.annotation.Autowired private CheckoutQuotes quotes;
    public CheckoutCoordinator(UserRepository users, OrderRepository orders,
            @Qualifier("clientCartService") CartService cart, OrderService service) {
        this.users=users; this.orders=orders; this.cart=cart; this.service=service;
    }
    public record Result(Order order, boolean replay) {}
    @Transactional
    public Result place(Integer userId, String token, String method, String address, String phone, String note, String coupon, java.math.BigDecimal expectedSubtotal) {
        return placeInternal(userId,token,method,address,phone,note,coupon,expectedSubtotal,null);
    }
    @Transactional
    public Result placeQuoted(Integer userId,String token,String method,String address,String phone,String note,String coupon,java.math.BigDecimal expectedSubtotal,String quote){
        if(quote==null || quote.isBlank()) throw new IllegalArgumentException("Thiếu báo giá, vui lòng tải lại checkout");
        return placeInternal(userId,token,method,address,phone,note,coupon,expectedSubtotal,quote);
    }
    private Result placeInternal(Integer userId,String token,String method,String address,String phone,String note,String coupon,java.math.BigDecimal expectedSubtotal,String quote){
        method = com.group4.ecommerceplatform.services.payment.PaymentMethods.normalize(method);
        var user = users.findByIdForUpdate(userId).orElseThrow();
        if (!Boolean.TRUE.equals(user.getIsActive())) throw new IllegalStateException("Tài khoản đã bị khóa");
        String code = "PCG-" + userId + "-" + java.util.UUID.fromString(token);
        var existing = orders.findByOrderCode(code);
        String fingerprint=QuoteCodec.digest(method==null?"":method.toUpperCase(java.util.Locale.ROOT),address,phone,note,QuoteCodec.coupon(coupon),
                expectedSubtotal==null?"":expectedSubtotal.stripTrailingZeros().toPlainString(),quote);
        if (existing.isPresent()) {
            if (existing.get().getCheckoutFingerprint()!=null && !fingerprint.equals(existing.get().getCheckoutFingerprint()))
                throw new IllegalArgumentException("Mã yêu cầu đã được dùng với nội dung khác");
            return new Result(existing.get(), true);
        }
        var items = cart.getCartItems(userId);
        if (items.isEmpty()) throw new IllegalArgumentException("Giỏ hàng trống");
        var subtotal=cart.calculateCartTotal(userId);
        if (expectedSubtotal==null || expectedSubtotal.compareTo(subtotal)!=0)
            throw new IllegalStateException("Giá giỏ hàng thay đổi, vui lòng tải lại trang thanh toán");
        var order = service.createOrderFromCart(user, code, items, subtotal, method, address, phone, note, coupon);
        if(quote!=null) quotes.verifyOrder(quote,userId,token,order.getOrderDetails(),coupon,order.getDiscountAmount(),order.getShippingFee());
        order.setCheckoutFingerprint(fingerprint);
        orders.save(order);
        cart.clearCart(userId);
        return new Result(order, false);
    }
}
