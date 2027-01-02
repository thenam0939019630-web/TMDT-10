package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.TransactionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionHistoryRepository extends JpaRepository<TransactionHistory, Integer> {
    List<TransactionHistory> findByOrderIdOrderByCreatedAtDesc(Integer orderId);
    boolean existsByPaymentGatewayAndTransactionCode(String gateway, String code);
    Optional<TransactionHistory> findByTransactionCode(String transactionCode);
    Optional<TransactionHistory> findByOrderIdAndTransactionCode(Integer orderId, String transactionCode);
}
