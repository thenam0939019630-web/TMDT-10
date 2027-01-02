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

    @Query("SELECT EXTRACT(DAY FROM COALESCE(o.completedAt, o.updatedAt)), EXTRACT(MONTH FROM COALESCE(o.completedAt, o.updatedAt)), SUM(o.finalPrice) " +
            "FROM Order o " +
            "WHERE EXTRACT(MONTH FROM COALESCE(o.completedAt, o.updatedAt)) = :month AND EXTRACT(YEAR FROM COALESCE(o.completedAt, o.updatedAt)) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus = 'DELIVERED' AND o.paymentMethod NOT IN ('SIMULATED','MOMO') " +
            "GROUP BY EXTRACT(DAY FROM COALESCE(o.completedAt, o.updatedAt)), EXTRACT(MONTH FROM COALESCE(o.completedAt, o.updatedAt)) " +
            "ORDER BY EXTRACT(DAY FROM COALESCE(o.completedAt, o.updatedAt)) ASC")
    List<Object[]> getMonthlyRevenueRaw(@Param("month") int month, @Param("year") int year);

    @Query("SELECT p.name, SUM(od.quantity) " +
            "FROM OrderDetail od " +
            "JOIN od.product p " +
            "JOIN od.order o " +
            "WHERE EXTRACT(MONTH FROM COALESCE(o.completedAt, o.updatedAt)) = :month AND EXTRACT(YEAR FROM COALESCE(o.completedAt, o.updatedAt)) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus = 'DELIVERED' AND o.paymentMethod NOT IN ('SIMULATED','MOMO') " +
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
            "WHERE EXTRACT(MONTH FROM COALESCE(o.completedAt, o.updatedAt)) = :month AND EXTRACT(YEAR FROM COALESCE(o.completedAt, o.updatedAt)) = :year " +
            "AND o.paymentStatus = 'PAID' AND o.shippingStatus = 'DELIVERED' AND o.paymentMethod NOT IN ('SIMULATED','MOMO') " +
            "GROUP BY c.name " +
            "ORDER BY SUM(od.quantity) DESC")
    List<Object[]> getCategorySalesRaw(@Param("month") int month, @Param("year") int year);

    @Query("select o.shippingStatus,count(o) from Order o where o.createdAt>=:start and o.createdAt<:end group by o.shippingStatus")
    List<Object[]> countByShippingStatus(@Param("start") java.time.LocalDateTime start,@Param("end") java.time.LocalDateTime end);
    @Query("select o.paymentStatus,count(o) from Order o where o.createdAt>=:start and o.createdAt<:end group by o.paymentStatus")
    List<Object[]> countByPaymentStatus(@Param("start") java.time.LocalDateTime start,@Param("end") java.time.LocalDateTime end);
}
