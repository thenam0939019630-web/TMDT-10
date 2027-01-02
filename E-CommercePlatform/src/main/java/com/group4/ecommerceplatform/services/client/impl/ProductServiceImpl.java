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

        return filterProducts(categoryId,brandId,minPrice,maxPrice,keyword,sort,pageable,null,null);
    }

    @Override
    public Page<Product> filterProducts(Integer categoryId,Integer brandId,BigDecimal minPrice,BigDecimal maxPrice,
            String keyword,String sort,Pageable pageable,String specKey,String specValue){
        if((minPrice!=null&&minPrice.signum()<0)||(maxPrice!=null&&maxPrice.signum()<0)
                ||(minPrice!=null&&maxPrice!=null&&minPrice.compareTo(maxPrice)>0))
            throw new IllegalArgumentException("Khoảng giá không hợp lệ");
        boolean key=specKey!=null&&!specKey.isBlank(), value=specValue!=null&&!specValue.isBlank();
        if(key!=value || (key&&(specKey.length()>100||specValue.length()>255||categoryId==null)))
            throw new IllegalArgumentException("Chọn danh mục, tên và giá trị thông số");
        if(!key)return productRepository.filterActiveProducts(categoryId,brandId,minPrice,maxPrice,keyword,sort,pageable);
        return productRepository.filterActiveProducts(categoryId,brandId,minPrice,maxPrice,keyword,sort,pageable,specKey,specValue);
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

        if (!Boolean.TRUE.equals(product.getIsActive()) || (product.getCategory() != null && !Boolean.TRUE.equals(product.getCategory().getIsActive())) || (product.getBrand() != null && !Boolean.TRUE.equals(product.getBrand().getIsActive()))) {
            throw new NotFoundException("Sản phẩm này hiện không còn bán");
        }

        return product;
    }
}
