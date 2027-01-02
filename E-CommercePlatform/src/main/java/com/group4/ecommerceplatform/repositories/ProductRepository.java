package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.customs.ProductRepositoryCustom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Integer>, ProductRepositoryCustom {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Integer id);
    Page<Product> findByNameContaining(String name, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true")
    Page<Product> findByIsActiveTrue(Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true AND p.category.id = :categoryId")
    Page<Product> findByCategoryIdAndIsActiveTrue(@Param("categoryId") Integer categoryId, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true AND p.brand.id = :brandId")
    Page<Product> findByBrandIdAndIsActiveTrue(@Param("brandId") Integer brandId, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true AND LOWER(p.name) LIKE LOWER(CONCAT('%',:name,'%'))")
    Page<Product> findByNameContainingIgnoreCaseAndIsActiveTrue(@Param("name") String name, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true ORDER BY p.price ASC")
    List<Product> findByIsActiveTrueOrderByPriceAsc();
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true AND p.isFeatured = true")
    List<Product> findByIsFeaturedTrueAndIsActiveTrue();
    Optional<Product> findBySku(String sku);
    Optional<Product> findBySlug(String slug);
    long countByCategoryId(Integer categoryId);
    long countByBrandId(Integer brandId);

    @Query("SELECT DISTINCT p FROM Product p " +
            "LEFT JOIN p.specifications s " +
            "WHERE p.isActive = true AND p.category.isActive = true AND p.brand.isActive = true " +
            "AND (:category IS NULL OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :category, '%')) " +
            "     OR LOWER(p.category.code) LIKE LOWER(CONCAT('%', :category, '%'))) " +
            "AND (:brand IS NULL OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :brand, '%'))) " +
            "AND (:minP IS NULL OR p.price >= :minP) " +
            "AND (:maxP IS NULL OR p.price <= :maxP) " +
            "AND (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "     OR LOWER(COALESCE(p.shortSpecs, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "     OR LOWER(COALESCE(s.specValue, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Product> findSmartSearch(
            @Param("category") String category,
            @Param("brand") String brand,
            @Param("minP") BigDecimal minP,
            @Param("maxP") BigDecimal maxP,
            @Param("keyword") String keyword
    );
}
