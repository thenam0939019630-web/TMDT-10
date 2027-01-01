package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.Order;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatsRepository extends JpaRepository<Order, Integer> {

    /**
     * Dùng JPQL EXTRACT(DAY/MONTH/YEAR) để chạy độc lập dialect trên cả SQL Server
     * (không phụ thuộc .NET CLR FORMAT trên SQL Server Linux / Azure SQL Edge) và H2 in-memory.
     */
    @Query("SELECT EXTRACT(DAY FROM o.createdAt), EXTRACT(MONTH FROM o.createdAt), SUM(o.finalPrice) " +
            "FROM Order o " +
            "WHERE EXTRACT(MONTH FROM o.createdAt) = :month AND EXTRACT(YEAR FROM o.createdAt) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus <> 'CANCELLED' " +
            "GROUP BY EXTRACT(DAY FROM o.createdAt), EXTRACT(MONTH FROM o.createdAt) " +
            "ORDER BY EXTRACT(DAY FROM o.createdAt) ASC")
    List<Object[]> getMonthlyRevenueRaw(@Param("month") int month, @Param("year") int year);

    @Query("SELECT p.name, SUM(od.quantity) " +
            "FROM OrderDetail od " +
            "JOIN od.product p " +
            "JOIN od.order o " +
            "WHERE EXTRACT(MONTH FROM o.createdAt) = :month AND EXTRACT(YEAR FROM o.createdAt) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus <> 'CANCELLED' " +
            "GROUP BY p.name " +
            "ORDER BY SUM(od.quantity) DESC")
    List<Object[]> getTopSellingRawPage(@Param("month") int month, @Param("year") int year, Pageable pageable);

    default List<Object[]> getTopSellingRaw(int month, int year) {
        return getTopSellingRawPage(month, year, PageRequest.of(0, 5));
    }

    @Query("SELECT COUNT(o) FROM Order o " +
            "WHERE EXTRACT(MONTH FROM o.createdAt) = :month " +
            "AND EXTRACT(YEAR FROM o.createdAt) = :year")
    Long countOrdersInMonthLong(@Param("month") int month, @Param("year") int year);

    default Integer countOrdersInMonth(int month, int year) {
        Long count = countOrdersInMonthLong(month, year);
        return count != null ? Math.toIntExact(count) : 0;
    }

    @Query("SELECT c.name, SUM(od.quantity) " +
            "FROM OrderDetail od " +
            "JOIN od.product p " +
            "JOIN p.category c " +
            "JOIN od.order o " +
            "WHERE EXTRACT(MONTH FROM o.createdAt) = :month AND EXTRACT(YEAR FROM o.createdAt) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus <> 'CANCELLED' " +
            "GROUP BY c.name " +
            "ORDER BY SUM(od.quantity) DESC")
    List<Object[]> getCategorySalesRaw(@Param("month") int month, @Param("year") int year);
}
