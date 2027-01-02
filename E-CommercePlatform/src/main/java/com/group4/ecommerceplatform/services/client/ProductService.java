package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.entities.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    Page<Product> getAllProducts(Pageable pageable);
    Page<Product> getProductsByCategory(Integer categoryId, Pageable pageable);
    Page<Product> searchProducts(String keyword, Pageable pageable);
    Page<Product> filterProducts(
            Integer categoryId,
            Integer brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword,
            String sort,
            Pageable pageable
    );
    Page<Product> filterProducts(Integer categoryId,Integer brandId,BigDecimal minPrice,BigDecimal maxPrice,
            String keyword,String sort,Pageable pageable,String specKey,String specValue);

    List<Product> getFeaturedProducts(int limit);
    Product getProductById(Integer id);
}
