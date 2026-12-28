package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.BrandRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.services.admin.BrandService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service("adminBrandService")
public class BrandServiceImpl implements BrandService {

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Brand> getAllBrands() {
        return brandRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    @Override
    @Transactional(readOnly = true)
    public Brand getBrandById(Integer id) {
        if (id == null || id <= 0) {
            throw new NotFoundException("Không tìm thấy thương hiệu");
        }
        return brandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thương hiệu"));
    }

    @Override
    @Transactional
    public Brand saveBrand(Brand brand) {
        if (brand == null || brand.getName() == null || brand.getName().trim().length() < 2) {
            throw new IllegalArgumentException("Tên thương hiệu phải có ít nhất 2 ký tự");
        }

        String name = brand.getName().trim();
        AdminInput.length(name, 150, "Tên thương hiệu");
        AdminInput.length(brand.getSlug(), 150, "Slug thương hiệu");
        AdminInput.length(brand.getDescription(), 500, "Mô tả thương hiệu");
        brand.setLogoUrl(AdminInput.imageUrl(brand.getLogoUrl()));
        String slug = (brand.getSlug() == null || brand.getSlug().isBlank())
                ? toSlug(name)
                : toSlug(brand.getSlug());

        if (brand.getId() != null) {
            Brand existing = getBrandById(brand.getId());
            brandRepository.findByNameIgnoreCase(name)
                    .filter(b -> !b.getId().equals(existing.getId()))
                    .ifPresent(b -> { throw new IllegalArgumentException("Tên thương hiệu đã tồn tại"); });
            brandRepository.findBySlug(slug)
                    .filter(b -> !b.getId().equals(existing.getId()))
                    .ifPresent(b -> { throw new IllegalArgumentException("Slug thương hiệu đã tồn tại"); });

            existing.setName(name);
            existing.setSlug(slug);
            existing.setLogoUrl(trimOrNull(brand.getLogoUrl(), 500));
            existing.setDescription(trimOrNull(brand.getDescription(), 500));
            if (brand.getIsActive() != null) {
                existing.setIsActive(brand.getIsActive());
            }
            return brandRepository.save(existing);
        }

        if (brandRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
        }
        if (brandRepository.findBySlug(slug).isPresent()) {
            throw new IllegalArgumentException("Slug thương hiệu đã tồn tại");
        }

        brand.setName(name);
        brand.setSlug(slug);
        brand.setLogoUrl(trimOrNull(brand.getLogoUrl(), 500));
        brand.setDescription(trimOrNull(brand.getDescription(), 500));
        if (brand.getIsActive() == null) {
            brand.setIsActive(true);
        }
        return brandRepository.save(brand);
    }

    @Override
    @Transactional
    public void toggleBrandStatus(Integer id) {
        Brand brand = getBrandById(id);
        brand.setIsActive(!Boolean.TRUE.equals(brand.getIsActive()));
        brandRepository.save(brand);
    }

    @Override
    @Transactional
    public void deleteBrand(Integer id) {
        Brand brand = getBrandById(id);
        long productCount = productRepository.countByBrandId(brand.getId());
        if (productCount > 0) {
            throw new IllegalStateException("Không thể xóa thương hiệu đang có " + productCount + " sản phẩm. Hãy chuyển sang trạng thái tạm ngưng.");
        }
        brandRepository.delete(brand);
    }

    private String trimOrNull(String value, int maxLen) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private String toSlug(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (normalized.isBlank()) {
            return "brand-" + System.currentTimeMillis();
        }
        return normalized.length() > 150 ? normalized.substring(0, 150) : normalized;
    }
}
