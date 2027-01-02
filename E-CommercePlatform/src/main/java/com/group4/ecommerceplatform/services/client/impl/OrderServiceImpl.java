package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.bank.BankConfig;
import com.group4.ecommerceplatform.bank.BankLedger;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.entities.OrderDetail;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.OrderDetailRepository;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import com.group4.ecommerceplatform.services.client.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementation của OrderService
 */
@Service
@Slf4j
public class OrderServiceImpl implements OrderService {
    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.services.BusinessAudit businessAudit;
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;


    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private BankConfig bank;

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("clientCartService")
    private com.group4.ecommerceplatform.services.client.CartService carts;

    @Autowired
    private BankLedger ledger;

    @Autowired(required=false) private com.group4.ecommerceplatform.security.CurrentUserHelper current;

    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired(required = false)
    private CouponClientService couponClientService;
    @org.springframework.beans.factory.annotation.Value("${checkout.shipping-fee:30000}") private BigDecimal shippingFee=BigDecimal.ZERO;


    @Override
    @Transactional
    public Order createOrderFromCart(User user, String orderCode, List<CartProduct> cartItems,
            BigDecimal cartTotal, String paymentMethod, String address, String phone, String note, String couponCode) {
        if (user == null || user.getId() == null || cartItems == null || cartItems.isEmpty()
                || orderCode == null || orderCode.isBlank() || orderCode.length() > 100
                || address == null || address.isBlank() || address.length() > 500
                || (phone != null && phone.length() > 20) || (note != null && note.length() > 500)) {
            throw new IllegalArgumentException("Thông tin đơn hàng không hợp lệ");
        }
        log.info("Creating order for user: {}, orderCode: {}", user.getId(), orderCode);

        // Chuẩn hóa paymentMethod (CASH -> COD cho PCGearDB)
        String normalizedMethod = com.group4.ecommerceplatform.services.payment.PaymentMethods.normalize(paymentMethod);
        boolean transfer = "BANK_TRANSFER".equals(normalizedMethod);
        if (transfer && (bank==null || !bank.available())) {
            throw new IllegalArgumentException("Chuyển khoản tạm ngưng. Vui lòng chọn COD.");
        }

        // Tạo Order
        Order order = new Order();
        order.setUser(user);
        order.setOrderCode(orderCode);
        order.setReceiverName(user.getFullName());
        order.setReceiverPhone(phone);
        order.setNote(note);
        order.setShippingAddress(address);
        BigDecimal total = cartTotal;
        order.setSubtotalPrice(total);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setFinalPrice(total);
        order.setPaymentMethod(normalizedMethod);

        // COD and bank transfers remain unpaid until verified.
        order.setPaymentStatus(("COD".equals(normalizedMethod)||transfer)?"UNPAID":"PENDING");
        order.setPaidAt(null);

        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        // Lưu đơn hàng
        order = orderRepository.save(order);

        // Tạo OrderDetails và cập nhật stock
        List<OrderDetail> orderDetails = new ArrayList<>();
        BigDecimal actualTotal = BigDecimal.ZERO;
        java.util.Set<Integer> productIds = new java.util.HashSet<>();
        // Acquire product locks in one stable order for checkout and compensation.
        List<CartProduct> sortedItems = new ArrayList<>(cartItems);
        if (sortedItems.stream().anyMatch(i -> i == null || i.getProductId() == null)) {
            throw new IllegalArgumentException("Sản phẩm đặt hàng không hợp lệ");
        }
        sortedItems.sort(java.util.Comparator.comparing(CartProduct::getProductId));
        for (CartProduct cartItem : sortedItems) {
            if (cartItem == null || cartItem.getProductId() == null || cartItem.getQuantity() == null
                    || cartItem.getQuantity() <= 0 || !productIds.add(cartItem.getProductId())) {
                throw new IllegalArgumentException("Sản phẩm hoặc số lượng đặt hàng không hợp lệ");
            }
            Product product = productRepository.findByIdForUpdate(cartItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));
            if (entityManager != null) entityManager.refresh(product, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            if (!Boolean.TRUE.equals(product.getIsActive()) || (product.getCategory() != null && !Boolean.TRUE.equals(product.getCategory().getIsActive())) || (product.getBrand() != null && !Boolean.TRUE.equals(product.getBrand().getIsActive()))) {
                throw new IllegalArgumentException("Sản phẩm hiện không còn bán");
            }
            actualTotal = actualTotal.add(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));

            // Kiểm tra số lượng tồn kho
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new RuntimeException("Sản phẩm '" + product.getName() + "' không đủ số lượng trong kho");
            }

            // Giảm số lượng tồn kho
            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            productRepository.save(product);
            if (businessAudit != null) businessAudit.stock(product.getId(), order.getId(), product.getStockQuantity()+cartItem.getQuantity(), product.getStockQuantity(), "SALE");

            log.info("Updated stock for product {}: {} -> {}",
                    product.getId(),
                    product.getStockQuantity() + cartItem.getQuantity(),
                    product.getStockQuantity());

            // Tạo OrderDetail
            OrderDetail orderDetail = new OrderDetail();
            orderDetail.setOrderId(order.getId());
            orderDetail.setProductId(product.getId());
            orderDetail.setProductNameSnapshot(product.getName());
            orderDetail.setProductSkuSnapshot(product.getSku());
            orderDetail.setQuantity(cartItem.getQuantity());
            orderDetail.setPrice(product.getPrice());
            orderDetail.setOrder(order);
            orderDetails.add(orderDetail);
        }

        if (cartTotal == null || actualTotal.compareTo(cartTotal) != 0) {
            throw new IllegalArgumentException("Giá giỏ hàng đã thay đổi, vui lòng tải lại giỏ hàng");
        }

        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalPrice = actualTotal;
        if (couponCode != null && !couponCode.isBlank()) {
            if (couponClientService == null) {
                throw new IllegalStateException("Dịch vụ mã giảm giá chưa khả dụng");
            }
            CouponClientService.ConsumedCoupon consumed =
                    com.group4.ecommerceplatform.services.competitive.CompetitiveRules.special(couponCode)
                    ? couponClientService.consumeCouponForCart(couponCode,actualTotal,user.getId(),orderDetails.stream().map(i->new com.group4.ecommerceplatform.services.client.QuoteCodec.Line(i.getProductId(),i.getQuantity(),i.getPrice())).toList())
                    : couponClientService.consumeCouponForOrder(couponCode, actualTotal);
            order.setCoupon(consumed.coupon());
            discountAmount = consumed.discountAmount();
            finalPrice = consumed.finalPrice();
        }

        order.setShippingFee(shippingFee);
        finalPrice=finalPrice.add(shippingFee);
        if (!"COD".equals(normalizedMethod)) {
            finalPrice = finalPrice.setScale(0, java.math.RoundingMode.HALF_UP);
        }
        if (!"COD".equals(normalizedMethod) && (finalPrice.signum() <= 0 || (transfer && finalPrice.precision() > 13))) {
            throw new IllegalArgumentException("Số tiền thanh toán không hợp lệ. Vui lòng chọn thanh toán COD.");
        }

        order.setSubtotalPrice(actualTotal);
        order.setDiscountAmount(discountAmount);
        order.setFinalPrice(finalPrice);
        // OrderDetail dùng khóa ghép được gán trước khi lưu, vì vậy Spring Data
        // có thể dùng merge() và trả về instance managed khác với object đầu vào.
        // Chỉ đưa các instance managed này vào collection của Order để tránh
        // Hibernate thấy hai object cùng OrderDetailId lúc flush.
        List<OrderDetail> savedOrderDetails = orderDetailRepository.saveAll(orderDetails);
        // Một số adapter/test double có thể không trả lại danh sách từ saveAll;
        // khi đó dùng chính input là an toàn vì không có merge persistence thật.
        if (savedOrderDetails == null || savedOrderDetails.isEmpty()) {
            savedOrderDetails = orderDetails;
        }
        // Giữ collection managed và thiết lập quan hệ hai chiều; thay thế collection
        // bằng một list mới sau saveAll có thể làm Hibernate merge cùng một
        // OrderDetail với cùng khóa ghép trong persistence context.
        order.getOrderDetails().addAll(savedOrderDetails);

        if (businessAudit != null) businessAudit.order(order, "CREATED", null);
        log.info("Order created successfully with ID: {}", order.getId());
        return order;
    }

    @Override
    @Transactional
    public Order checkoutTransfer(User user, String orderCode, List<CartProduct> items, BigDecimal total,
                                  String address, String phone, String note, String coupon) {
        Order order = createOrderFromCart(user, orderCode, items, total, "BANK_TRANSFER", address, phone, note, coupon);
        carts.clearCart(user.getId());
        return order;
    }

    @Override
    public User findUserById(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng với ID: " + userId));
    }

    @Override
    public org.springframework.data.domain.Page<Order> pageOrders(Integer userId,org.springframework.data.domain.Pageable pageable){return orderRepository.findByUserIdAndHiddenByCustomerFalseOrderByCreatedAtDescIdDesc(userId,pageable);}

    @Override
    public List<Order> getOrdersByUserId(Integer userId) {
        User user = findUserById(userId);
        return orderRepository.findByUserOrderByCreatedAtDesc(user).stream().filter(o -> !o.isHiddenByCustomer()).toList();
    }

    @Override
    public Order getOrderDetail(Integer orderId, Integer userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng"));

        // Kiểm tra đơn hàng có thuộc về user này không
        if (!order.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bạn không có quyền xem đơn hàng này");
        }

        return order;
    }

    @Override
    public Order findByOrderCode(String orderCode) {
        return orderRepository.findByOrderCode(orderCode).orElse(null);
    }

    @Override
    @Transactional
    public void cancelOrder(Integer orderId) {
        cancelOrderWithReason(orderId, "Hủy đơn hàng");
    }

    @Transactional
    public void cancelOrderWithReason(Integer orderId, String reason) {
        cancelInternal(orderId,null,reason);
    }
    @Override @Transactional
    public void customerCancel(Integer orderId,Integer userId,String reason){
        if(userId==null)throw new SecurityException("Không xác định tài khoản");
        cancelInternal(orderId,userId,reason);
    }
    @Override @Transactional
    public boolean cancelOwnOrder(Integer orderId,Integer customerId){
        if(customerId==null) throw new SecurityException("Không xác định tài khoản");
        return cancelInternal(orderId,customerId,"Khách hủy đơn");
    }
    private boolean cancelInternal(Integer orderId,Integer userId,String reason){
        if (reason == null || reason.isBlank() || reason.length() > 500) throw new IllegalArgumentException("Lý do hủy không hợp lệ");
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng"));

        if(userId!=null && (!userId.equals(order.getUser().getId()) || !(order.isBankTransfer() || ("COD".equals(order.getPaymentMethod()) && "PENDING".equals(order.getShippingStatus())))))
            throw new IllegalArgumentException("Không thể hủy đơn này");
        if (!order.canCancelBeforeShipping()) {
            throw new RuntimeException("Không thể hủy đơn ở trạng thái hiện tại");
        }

        boolean refund=order.isBankTransfer() && "PAID".equals(order.getPaymentStatus());
        order.setPaymentStatus(refund?"REFUND_PENDING":"CANCELLED");
        if(order.isBankTransfer()) ledger.record(order,current==null?order.getUser():current.getCurrentUser().orElse(order.getUser()),refund?"REFUND_REQUEST":"CANCEL",refund?"PENDING":"FAILED",null,null);
        order.setShippingStatus("CANCELLED");
        for (OrderDetail detail : order.getOrderDetails().stream()
                .sorted(java.util.Comparator.comparing(OrderDetail::getProductId)).toList()) {
            Product product = productRepository.findByIdForUpdate(detail.getProductId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));
            product.setStockQuantity(Math.addExact(product.getStockQuantity(), detail.getQuantity()));
            productRepository.save(product);
            if (businessAudit != null) businessAudit.stock(product.getId(), order.getId(), product.getStockQuantity()-detail.getQuantity(), product.getStockQuantity(), "CANCEL_RESTORE");
        }
        if (order.getCoupon() != null && couponClientService != null) {
            couponClientService.releaseCouponUsage(order.getCoupon().getId());
        }
        order.setUpdatedAt(java.time.LocalDateTime.now());
        orderRepository.save(order);

        if (businessAudit != null) businessAudit.order(order, "CANCELLED", reason);
        log.info("Order {} has been cancelled", orderId);
        return refund;
    }

    @Override
    @Transactional
    public void deleteOrder(Integer orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng"));

        // Chỉ cho phép xóa đơn hàng đã bị hủy
        if (!"COD".equals(order.getPaymentMethod()) || !"CANCELLED".equals(order.getPaymentStatus())) {
            throw new RuntimeException("Chỉ có thể xóa đơn hàng đã bị hủy");
        }

        // Xóa đơn hàng
        order.setHiddenByCustomer(true);
        orderRepository.save(order);

        log.info("Order {} hidden by customer", orderId);
    }

    @Override
    @Transactional
    public void confirmReceived(Integer orderId, Integer userId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng"));

        if (!order.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bạn không có quyền thực hiện hành động này");
        }

        if (order.isLegacyPayment()) throw new IllegalStateException("Đơn phương thức cũ chỉ lưu lịch sử");
        if (!"DELIVERING".equals(order.getShippingStatus())) {
            throw new RuntimeException("Chỉ có thể xác nhận nhận hàng khi đơn hàng đang giao");
        }

        if ("COD".equals(order.getPaymentMethod()) && java.util.Set.of("PENDING","UNPAID").contains(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
            order.setPaidAt(LocalDateTime.now());
        }
        if (!"PAID".equals(order.getPaymentStatus())) throw new IllegalStateException("Đơn hàng chưa thanh toán");
        order.setShippingStatus("DELIVERED");
        order.setCompletedAt(LocalDateTime.now());
        order.setUpdatedAt(java.time.LocalDateTime.now());
        orderRepository.save(order);

        if (businessAudit != null) businessAudit.order(order, "RECEIVED", null);
        log.info("Order {} confirmed as received by user {}", orderId, userId);
    }
}
