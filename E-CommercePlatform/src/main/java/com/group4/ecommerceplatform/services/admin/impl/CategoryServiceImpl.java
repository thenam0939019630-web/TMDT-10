package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.CategoryRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.services.admin.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service("adminCategoryService")
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Override
    @Transactional
    public void saveCategory(Category category) {
        validateLengths(category);
        if (category == null || category.getName() == null || category.getName().trim().length() < 2) {
            throw new IllegalArgumentException("Tên danh mục phải có ít nhất 2 ký tự");
        }
        category.setName(category.getName().trim());
        ensureDefaults(category);

        if (categoryRepository.findByCodeIgnoreCase(category.getCode()).isPresent()) {
            throw new IllegalArgumentException("Mã danh mục (code) đã tồn tại");
        }
        if (categoryRepository.findBySlug(category.getSlug()).isPresent()) {
            throw new IllegalArgumentException("Slug danh mục đã tồn tại");
        }

        categoryRepository.save(category);
    }

    @Override
    @Transactional
    public void updateCategory(Category category) {
        validateLengths(category);
        if (category == null || category.getName() == null || category.getName().trim().length() < 2) {
            throw new IllegalArgumentException("Tên danh mục phải có ít nhất 2 ký tự");
        }
        Category existing = getCategoryById(category.getId());
        existing.setName(category.getName().trim());
        if (category.getCode() != null && !category.getCode().isBlank()) {
            String code = limit(category.getCode().trim().toUpperCase(Locale.ROOT), 50);
            categoryRepository.findByCodeIgnoreCase(code)
                    .filter(c -> !c.getId().equals(existing.getId()))
                    .ifPresent(c -> { throw new IllegalArgumentException("Mã danh mục (code) đã tồn tại"); });
            existing.setCode(code);
        }
        if (category.getSlug() != null && !category.getSlug().isBlank()) {
            String slug = limit(toSlug(category.getSlug()), 150);
            categoryRepository.findBySlug(slug)
                    .filter(c -> !c.getId().equals(existing.getId()))
                    .ifPresent(c -> { throw new IllegalArgumentException("Slug danh mục đã tồn tại"); });
            existing.setSlug(slug);
        }
        if (category.getDescription() != null) {
            existing.setDescription(category.getDescription().isBlank() ? null : limit(category.getDescription().trim(), 500));
        }
        if (category.getIcon() != null) {
            existing.setIcon(category.getIcon().isBlank() ? null : limit(category.getIcon().trim(), 100));
        }
        if (category.getDisplayOrder() != null) {
            existing.setDisplayOrder(Math.max(0, category.getDisplayOrder()));
        }
        if (category.getIsActive() != null) {
            existing.setIsActive(category.getIsActive());
        }
        ensureDefaults(existing);
        categoryRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "displayOrder", "id"));
    }

    @Override
    @Transactional(readOnly = true)
    public Category getCategoryById(Integer id) {
        if (id == null || id <= 0) {
            throw new NotFoundException("Category not found");
        }
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
    }

    @Override
    @Transactional
    public void toggleCategoryStatus(Integer id) {
        Category category = getCategoryById(id);
        category.setIsActive(!Boolean.TRUE.equals(category.getIsActive()));
        categoryRepository.save(category);
    }

    @Override
    @Transactional
    public void deleteCategory(Integer id) {
        Category category = getCategoryById(id);
        long count = productRepository.countByCategoryId(category.getId());
        if (count > 0) {
            throw new IllegalStateException("Không thể xóa danh mục đang có " + count + " sản phẩm. Hãy chuyển sang trạng thái tạm ngưng.");
        }
        categoryRepository.delete(category);
    }

    private void validateLengths(Category category) {
        if (category == null) throw new IllegalArgumentException("Thông tin danh mục không được để trống");
        AdminInput.length(category.getName(), 255, "Tên danh mục");
        AdminInput.length(category.getCode(), 50, "Mã danh mục");
        AdminInput.length(category.getSlug(), 150, "Slug danh mục");
        AdminInput.length(category.getDescription(), 500, "Mô tả danh mục");
        AdminInput.length(category.getIcon(), 100, "Icon danh mục");
    }

    private void ensureDefaults(Category category) {
        String slugBase = toSlug(category.getName());
        if (category.getSlug() == null || category.getSlug().isBlank()) {
            category.setSlug(limit(slugBase, 150));
        } else {
            category.setSlug(limit(toSlug(category.getSlug()), 150));
        }
        if (category.getCode() == null || category.getCode().isBlank()) {
            category.setCode(limit(slugBase.replace("-", "_").toUpperCase(Locale.ROOT), 50));
        } else {
            category.setCode(limit(category.getCode().trim().toUpperCase(Locale.ROOT), 50));
        }
        if (category.getDisplayOrder() == null || category.getDisplayOrder() < 0) {
            category.setDisplayOrder(0);
        }
        if (category.getIsActive() == null) {
            category.setIsActive(true);
        }
    }

    private String limit(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return "category-" + System.currentTimeMillis();
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return normalized.isBlank() ? "category-" + System.currentTimeMillis() : normalized;
    }
}
