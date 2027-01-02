package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT o FROM Order o WHERE o.orderCode = :code")
    Optional<Order> findByOrderCodeForUpdate(@org.springframework.data.repository.query.Param("code") String code);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Integer id);

    /**
     * Tìm đơn hàng theo order code
     */
    Optional<Order> findByOrderCode(String orderCode);

    /**
     * Tìm tất cả đơn hàng của user, sắp xếp theo thời gian tạo mới nhất
     */
    List<Order> findByUserOrderByCreatedAtDesc(User user);

    Page<Order> findByUserIdAndHiddenByCustomerFalseOrderByCreatedAtDescIdDesc(Integer userId,Pageable pageable);

    Optional<Order> findByIdAndPaymentMethod(Integer id, String paymentMethod);

    @org.springframework.data.jpa.repository.Query("""
        SELECT o FROM Order o WHERE (o.orderCode LIKE CONCAT('%',:keyword,'%') OR
                (o.paymentMethod='BANK_TRANSFER' AND CONCAT('PCGEAR',CAST(o.id AS string))=UPPER(:keyword)))
            AND (:method='' OR o.paymentMethod=:method)
            AND (:state='' OR o.paymentStatus=:state OR (:state='CANCELLED' AND o.shippingStatus='CANCELLED')
                 OR (:state='UNPAID' AND o.paymentStatus='PENDING'))
            ORDER BY o.createdAt DESC
        """)
    Page<Order> filterOrders(String keyword, String method, String state, Pageable pageable);

    Page<Order> findByOrderCodeContainingOrderByCreatedAtDesc(String orderCode, Pageable pageable);
}
