package com.group4.ecommerceplatform.services.admin;

import com.group4.ecommerceplatform.entities.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {
    void saveProduct(Product product);
    Product saveProductWithDetails(
            Product product,
            List<String> specKeys,
            List<String> specNames,
            List<String> specValues,
            List<String> specUnits,
            List<String> specGroups,
            List<String> galleryUrls
    );
    Product getProductById(Integer id);
    Page<Product> getProductList(String keyword, Pageable pageable);
    void toggleProductStatus(Integer id);
}
