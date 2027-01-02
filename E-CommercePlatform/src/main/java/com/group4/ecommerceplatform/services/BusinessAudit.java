package com.group4.ecommerceplatform.services;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class BusinessAudit {
    private final JdbcTemplate jdbc;
    @org.springframework.beans.factory.annotation.Value("${pcgear.mail.enabled:false}")
    private boolean mailEnabled;
    public BusinessAudit(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private Integer actor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof CustomUserDetails d ? d.getId() : null;
    }
    public void stock(Integer product, Integer order, int before, int after, String type) {
        stock(product,order,before,after,type,type);
    }
    public void stock(Integer product,Integer order,int before,int after,String type,String reason){
        if (before == after) return;
        jdbc.update("insert into inventory_transactions(product_id,order_id,quantity_before,quantity_after,quantity_delta,event_type,actor_id,reason,created_at) values(?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP)",
                product, order, before, after, after-before, type, actor(), reason);
    }
    public void order(Order order, String event, String reason) {
        jdbc.update("insert into order_status_history(order_id,payment_status,shipping_status,event_type,reason,actor_id,created_at) values(?,?,?,?,?,?,CURRENT_TIMESTAMP)",
                order.getId(), order.getPaymentStatus(), order.getShippingStatus(), event, reason, actor());
        // Same business transaction as audit and stock; rollback cannot leave a notification.
        // Legacy demo accounts have NULL email_verified_at; do not send to unverified seed addresses.
        if(mailEnabled){
            String title = "CREATED".equals(event) ? "PCGear Store – Xác nhận đơn hàng" : "PCGear Store – Cập nhật đơn hàng";
            if ("SIMULATED".equals(order.getPaymentMethod()) || "MOMO".equals(order.getPaymentMethod())) title = "[THỬ NGHIỆM - KHÔNG THU TIỀN] " + title;
            String body = "Mã đơn: "+order.getOrderCode()+"\nPhương thức: "+order.getPaymentMethodLabel()+"\nThanh toán: "+order.getPaymentStatusLabel()+
                "\nGiao hàng: "+order.getShippingStatus()+"\nVui lòng đăng nhập PCGear Store để kiểm tra chi tiết.";
            jdbc.update("insert into email_outbox(order_id,recipient,subject,body,state,attempts,next_attempt_at,created_at) "+
                "select o.id,u.email,?,?,'PENDING',0,?,? from orders o join users u on o.user_id=u.id where o.id=? and u.email_verified_at is not null",
                title,body,java.sql.Timestamp.from(java.time.Instant.now()),java.sql.Timestamp.from(java.time.Instant.now()),order.getId());
        }
    }
}
