package com.group4.ecommerceplatform.bank;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BankPaymentService {
    private final CurrentUserHelper current;
    private final OrderRepository orders;
    private final TransactionHistoryRepository history;
    private final BankLedger ledger;
    private final com.group4.ecommerceplatform.services.BusinessAudit audit;

    private static AccessDeniedException denied() {
        return new AccessDeniedException("Không có quyền truy cập giao dịch");
    }

    private User actor(String role) {
        return current.getCurrentUser().filter(u -> role.equals(u.getRole()) && u.getIsActive())
                .orElseThrow(BankPaymentService::denied);
    }

    private Order owned(int id, boolean lock) {
        User user=actor("USER");
        return (lock ? orders.findByIdForUpdate(id) : orders.findById(id))
                .filter(o -> o.isBankTransfer() && user.getId().equals(o.getUser().getId()))
                .orElseThrow(BankPaymentService::denied);
    }

    @Transactional(readOnly=true)
    public Order view(int id) { return owned(id,false); }

    @Transactional
    public void report(int id) {
        Order order=owned(id,true);
        if ("PENDING_VERIFICATION".equals(order.getPaymentStatus())) return;
        if (!order.isAwaitingTransfer()) throw new IllegalArgumentException("Đơn không còn chờ thanh toán");
        order.setPaymentStatus("PENDING_VERIFICATION");
        order.setReportedAt(LocalDateTime.now());
        ledger.record(order,order.getUser(),"REPORT","PENDING",null,null);
        audit.order(order,"BANK_REPORT",null);
    }

    @Transactional
    public void review(int id, String action, String code, String note) {
        User admin=actor("ADMIN");
        Order order=orders.findByIdForUpdate(id).filter(Order::isBankTransfer)
                .orElseThrow(BankPaymentService::denied);
        String status=order.getPaymentStatus();
        String comment=note==null ? "" : note.strip();
        if (comment.length()>500) throw new IllegalArgumentException("Ghi chú tối đa 500 ký tự");
        boolean refund="REFUND".equals(action);
        if (refund) {
            if (!"REFUND_PENDING".equals(status) || !"CANCELLED".equals(order.getShippingStatus()))
                throw new IllegalArgumentException("Không có yêu cầu hoàn tiền đang chờ");
        } else {
            if (!"PENDING_VERIFICATION".equals(status) || !"PENDING".equals(order.getShippingStatus()))
                throw new IllegalArgumentException("Đơn không còn chờ đối soát");
            if ("REJECT".equals(action) || "RECHECK".equals(action)) {
                if (comment.isBlank()) throw new IllegalArgumentException("Cần ghi lý do đối soát");
                order.setPaymentStatus("REJECT".equals(action) ? "FAILED" : "UNPAID");
                ledger.record(order,admin,action,"FAILED",null,comment);
                audit.order(order,"BANK_"+action,comment);
                return;
            }
            if (!"CONFIRM".equals(action)) throw new IllegalArgumentException("Thao tác không hợp lệ");
        }
        if (code==null || !code.strip().matches("[A-Za-z0-9][A-Za-z0-9./_-]{2,99}"))
            throw new IllegalArgumentException("Nhập mã ngân hàng từ 3 đến 100 ký tự");
        String reference=code.strip().toUpperCase(Locale.ROOT);
        if (history.existsByPaymentGatewayAndTransactionCode("BANK_TRANSFER",reference))
            throw new IllegalArgumentException("Mã giao dịch đã sử dụng");
        order.setPaymentStatus(refund ? "REFUNDED" : "PAID");
        if (!refund) order.setPaidAt(LocalDateTime.now());
        ledger.record(order,admin,action,refund ? "REFUNDED" : "SUCCESS",reference,comment);
        audit.order(order,"BANK_"+action,comment);
    }
}
