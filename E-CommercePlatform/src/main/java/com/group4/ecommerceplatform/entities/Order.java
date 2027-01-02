package com.group4.ecommerceplatform.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "order_code", length = 100, nullable = false, unique = true)
    private String orderCode;

    @Column(name = "receiver_name", columnDefinition = "VARCHAR(255)")
    private String receiverName;

    @Column(name = "receiver_phone", length = 20)
    private String receiverPhone;

    @Column(name = "shipping_address", columnDefinition = "VARCHAR(500)", nullable = false)
    private String shippingAddress;

    @Column(name = "note", columnDefinition = "VARCHAR(500)")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id")
    private Coupon coupon;

    @Column(name = "subtotal_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal subtotalPrice = BigDecimal.ZERO;

    @Column(name = "discount_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "final_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal finalPrice = BigDecimal.ZERO;

    @Column(name = "payment_method", length = 50, nullable = false)
    private String paymentMethod;

    @Column(name = "payment_status", length = 50, nullable = false)
    private String paymentStatus = "PENDING";

    @Column(name = "shipping_status", length = 50, nullable = false)
    private String shippingStatus = "PENDING";

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "hidden_by_customer", nullable = false)
    private boolean hiddenByCustomer;

    @Column(name = "checkout_fingerprint", length = 64)
    private String checkoutFingerprint;

    @Column(name = "shipping_fee", precision=18, scale=2, nullable=false)
    private BigDecimal shippingFee=BigDecimal.ZERO;


    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderDetail> orderDetails = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<TransactionHistory> transactionHistories = new ArrayList<>();

    /**
     * Alias tương thích ngược cho các template/service cũ gọi order.address trong giai đoạn chuyển đổi.
     */
    @Transient
    public String getAddress() {
        return this.shippingAddress;
    }

    public void setAddress(String address) {
        this.shippingAddress = address;
    }

    @Column(name = "reported_at")
    private LocalDateTime reportedAt;

    public boolean isBankTransfer() { return "BANK_TRANSFER".equals(paymentMethod); }

    public String getTransferMemo() { return isBankTransfer() ? "PCGEAR" + id : null; }

    public boolean isAwaitingTransfer() {
        return isBankTransfer() && "PENDING".equals(shippingStatus)
                && ("UNPAID".equals(paymentStatus) || "FAILED".equals(paymentStatus));
    }

    public boolean isLegacyPayment() { return !java.util.Set.of("COD","BANK_TRANSFER").contains(paymentMethod == null ? "" : paymentMethod); }

    public boolean canCancelBeforeShipping() {
        if (paymentStatus == null || isLegacyPayment()) return false;
        if (isBankTransfer()) {
            return ("PENDING".equals(shippingStatus) || "PROCESSING".equals(shippingStatus))
                    && java.util.Set.of("UNPAID","PENDING_VERIFICATION","FAILED","PAID").contains(paymentStatus);
        }
        return ("PENDING".equals(paymentStatus) || ("COD".equals(paymentMethod) && "UNPAID".equals(paymentStatus)))
                && ("PENDING".equals(shippingStatus) || "PROCESSING".equals(shippingStatus) || "PACKAGING".equals(shippingStatus));
    }

    public String getPaymentMethodLabel() {
        if(paymentMethod==null) return "Không xác định";
        return switch(paymentMethod) {
            case "BANK_TRANSFER" -> "Chuyển khoản VietQR";
            case "COD" -> "COD – khi nhận hàng";
            case "MOMO" -> "MoMo Sandbox (lịch sử)";
            case "MOMO_PERSONAL" -> "QR MoMo cá nhân (lịch sử)";
            case "SIMULATED" -> "Mô phỏng (lịch sử)";
            default -> paymentMethod;
        };
    }

    public String getPaymentStatusLabel() {
        if (paymentStatus == null) {
            return "Không xác định";
        }
        return ("SIMULATED".equals(paymentMethod) ? "Mô phỏng: " : "MOMO".equals(paymentMethod) ? "Sandbox: " : "") + switch (paymentStatus) {
            case "PENDING_VERIFICATION" -> "Chờ xác nhận chuyển khoản";
            case "REFUND_PENDING" -> "Chờ hoàn tiền";
            case "PAID" -> "Đã thanh toán";
            case "PENDING" -> "Chờ thanh toán";
            case "UNPAID" -> "Chưa thanh toán";
            case "FAILED" -> "Thanh toán thất bại";
            case "REFUNDED" -> "Đã hoàn tiền";
            case "CANCELLED" -> "Đã hủy";
            default -> "Không xác định";
        };
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.subtotalPrice == null && this.finalPrice != null) {
            this.subtotalPrice = this.finalPrice;
        }
        if (this.discountAmount == null) {
            this.discountAmount = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
