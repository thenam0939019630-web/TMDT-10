package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.ProductSpecification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSpecificationRepository extends JpaRepository<ProductSpecification, Integer> {
    List<ProductSpecification> findByProductIdOrderBySortOrderAscIdAsc(Integer productId);
    Optional<ProductSpecification> findByProductIdAndSpecKey(Integer productId, String specKey);
    List<ProductSpecification> findByProductIdIn(Iterable<Integer> productIds);
    void deleteByProductId(Integer productId);
}
