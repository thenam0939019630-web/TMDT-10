package com.group4.ecommerceplatform.repositories.customs;

import com.group4.ecommerceplatform.entities.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface ProductRepositoryCustom {

    Page<Product> filterActiveProducts(
            Integer categoryId,
            Integer brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword,
            String sort,
            Pageable pageable
    );
    Page<Product> filterActiveProducts(Integer categoryId,Integer brandId,BigDecimal minPrice,BigDecimal maxPrice,
            String keyword,String sort,Pageable pageable,String specKey,String specValue);

}
