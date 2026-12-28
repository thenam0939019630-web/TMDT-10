package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatsRepository extends JpaRepository<Order, Integer> {

    /**
     * Dùng CONVERT(VARCHAR(5), created_at, 105) thay cho FORMAT(created_at, 'dd-MM')
     * để tránh lỗi .NET CLR bị tắt trên SQL Server Linux / Azure SQL Edge.
     */
    @Query(value = "SELECT CONVERT(VARCHAR(5), created_at, 105) AS label, SUM(final_price) AS value " +
            "FROM orders " +
            "WHERE MONTH(created_at) = :month AND YEAR(created_at) = :year AND payment_status = 'PAID' " +
            "GROUP BY CONVERT(VARCHAR(5), created_at, 105) " +
            "ORDER BY MIN(created_at)", nativeQuery = true)
    List<Object[]> getMonthlyRevenueRaw(@Param("month") int month, @Param("year") int year);

    @Query(value = "SELECT TOP 5 p.name AS label, SUM(od.quantity) AS value " +
            "FROM order_details od " +
            "JOIN products p ON od.product_id = p.id " +
            "JOIN orders o ON od.order_id = o.id " +
            "WHERE MONTH(o.created_at) = :month AND YEAR(o.created_at) = :year " +
            "GROUP BY p.name " +
            "ORDER BY value DESC", nativeQuery = true)
    List<Object[]> getTopSellingRaw(@Param("month") int month, @Param("year") int year);

    @Query(value = "SELECT COUNT(*) FROM orders " +
            "WHERE MONTH(created_at) = :month " +
            "AND YEAR(created_at) = :year", nativeQuery = true)
    Integer countOrdersInMonth(@Param("month") int month, @Param("year") int year);

    @Query(value = "SELECT c.name AS label, SUM(od.quantity) AS value " +
            "FROM order_details od " +
            "JOIN products p ON od.product_id = p.id " +
            "JOIN categories c ON p.category_id = c.id " +
            "JOIN orders o ON od.order_id = o.id " +
            "WHERE MONTH(o.created_at) = :month AND YEAR(o.created_at) = :year " +
            "GROUP BY c.name " +
            "ORDER BY value DESC", nativeQuery = true)
    List<Object[]> getCategorySalesRaw(@Param("month") int month, @Param("year") int year);
}
