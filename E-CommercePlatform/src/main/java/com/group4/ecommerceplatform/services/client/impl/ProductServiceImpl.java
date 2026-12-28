package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.services.client.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service("clientProductService")
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Override
    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findByIsActiveTrue(pageable);
    }

    @Override
    public Page<Product> getProductsByCategory(Integer categoryId, Pageable pageable) {
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("ID danh mục không hợp lệ");
        }
        return productRepository.findByCategoryIdAndIsActiveTrue(categoryId, pageable);
    }

    @Override
    public Page<Product> searchProducts(String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts(pageable);
        }
        return productRepository.findByNameContainingIgnoreCaseAndIsActiveTrue(keyword.trim(), pageable);
    }

    @Override
    public Page<Product> filterProducts(
            Integer categoryId,
            Integer brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword,
            String sort,
            Pageable pageable) {

        BigDecimal effectiveMin = minPrice == null ? null : minPrice.max(BigDecimal.ZERO);
        BigDecimal effectiveMax = maxPrice == null ? null : maxPrice.max(BigDecimal.ZERO);

        // Nếu người dùng nhập minPrice > maxPrice thì tự động hoán đổi để tránh lỗi bất ngờ
        if (effectiveMin != null && effectiveMax != null && effectiveMin.compareTo(effectiveMax) > 0) {
            BigDecimal temp = effectiveMin;
            effectiveMin = effectiveMax;
            effectiveMax = temp;
        }

        return productRepository.filterActiveProducts(
                categoryId, brandId, effectiveMin, effectiveMax, keyword, sort, pageable
        );
    }

    @Override
    public List<Product> getFeaturedProducts(int limit) {
        int safeLimit = Math.max(1, limit);
        return productRepository.findByIsFeaturedTrueAndIsActiveTrue()
                .stream()
                .limit(safeLimit)
                .toList();
    }

    @Override
    public Product getProductById(Integer id) {
        if (id == null || id <= 0) {
            throw new NotFoundException("Không tìm thấy sản phẩm");
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm với ID: " + id));

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new NotFoundException("Sản phẩm này hiện không còn bán");
        }

        return product;
    }
}
