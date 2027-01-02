package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.*;
import com.group4.ecommerceplatform.services.admin.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;

@Service("adminProductService")
public class ProductServiceImpl implements ProductService {
    @org.springframework.beans.factory.annotation.Autowired
    private com.group4.ecommerceplatform.services.BusinessAudit businessAudit;


    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductSpecificationRepository specificationRepository;

    @Autowired
    private ProductImageRepository imageRepository;

    @Transactional
    @Override
    public void saveProduct(Product product) {
        saveProductInternal(product);
    }

    @Transactional
    @Override
    public Product saveProductWithDetails(
            Product product,
            List<String> specKeys,
            List<String> specNames,
            List<String> specValues,
            List<String> specUnits,
            List<String> specGroups,
            List<String> galleryUrls) {

        if (galleryUrls != null) galleryUrls.forEach(AdminInput::imageUrl);
        Product saved = saveProductInternal(product);

        if (specKeys != null) {
            syncSpecifications(saved, specKeys, specNames, specValues, specUnits, specGroups);
        }
        if (galleryUrls != null) {
            syncImages(saved, galleryUrls);
        }

        return saved;
    }

    private Product saveProductInternal(Product product) {
        validateProduct(product);

        Category category = categoryRepository.findById(product.getCategory().getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
        product.setCategory(category);

        Brand brand = brandRepository.findById(product.getBrand().getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thương hiệu"));
        product.setBrand(brand);

        if (product.getId() != null) {
            Product existing = productRepository.findByIdForUpdate(product.getId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));

            if (product.getSku() != null && !product.getSku().isBlank()) {
                String normalizedSku = product.getSku().trim().toUpperCase(Locale.ROOT);
                AdminInput.length(normalizedSku, 100, "Mã SKU");
                productRepository.findBySku(normalizedSku)
                        .filter(p -> !p.getId().equals(existing.getId()))
                        .ifPresent(p -> { throw new IllegalArgumentException("Mã SKU đã tồn tại"); });
                existing.setSku(normalizedSku);
            }
            if (product.getSlug() != null && !product.getSlug().isBlank()) {
                String normalizedSlug = toSlug(product.getSlug());
                productRepository.findBySlug(normalizedSlug)
                        .filter(p -> !p.getId().equals(existing.getId()))
                        .ifPresent(p -> { throw new IllegalArgumentException("Slug sản phẩm đã tồn tại"); });
                existing.setSlug(normalizedSlug);
            }

            existing.setName(product.getName().trim());
            existing.setCategory(category);
            existing.setBrand(brand);
            existing.setPrice(product.getPrice());
            existing.setOriginalPrice(product.getOriginalPrice());
            int stockBefore = existing.getStockQuantity();
            if (product.getExpectedStockQuantity() != null && product.getExpectedStockQuantity() != stockBefore) throw new IllegalStateException("Tồn kho đã thay đổi, vui lòng tải lại trang");
            if(stockBefore!=product.getStockQuantity() && product.getExpectedStockQuantity()!=null &&
                (product.getStockReason()==null || product.getStockReason().isBlank() || product.getStockReason().length()>500))
                throw new IllegalArgumentException("Vui lòng nhập lý do điều chỉnh tồn kho");
            existing.setStockQuantity(product.getStockQuantity());
            existing.setWarrantyMonths(product.getWarrantyMonths() != null ? product.getWarrantyMonths() : 12);
            existing.setThumbnailUrl(product.getThumbnailUrl() != null && !product.getThumbnailUrl().isBlank()
                    ? product.getThumbnailUrl().trim() : null);
            existing.setShortSpecs(product.getShortSpecs() != null && !product.getShortSpecs().isBlank()
                    ? product.getShortSpecs().trim() : null);
            existing.setDescription(product.getDescription());
            existing.setIsActive(product.getIsActive() != null ? product.getIsActive() : true);
            existing.setIsFeatured(product.getIsFeatured() != null ? product.getIsFeatured() : existing.getIsFeatured());
            Product saved = productRepository.save(existing);
            if (businessAudit != null) businessAudit.stock(saved.getId(), null, stockBefore, saved.getStockQuantity(), "ADMIN_ADJUST", product.getStockReason());
            return saved;
        }

        if (product.getSku() == null || product.getSku().isBlank()) {
            product.setSku(category.getCode() + "-" + System.currentTimeMillis());
        } else {
            String normalizedSku = product.getSku().trim().toUpperCase(Locale.ROOT);
            AdminInput.length(normalizedSku, 100, "Mã SKU");
            if (productRepository.findBySku(normalizedSku).isPresent()) {
                throw new IllegalArgumentException("Mã SKU đã tồn tại");
            }
            product.setSku(normalizedSku);
        }

        if (product.getSlug() == null || product.getSlug().isBlank()) {
            String baseSlug = toSlug(product.getName());
            String slug = baseSlug;
            if (productRepository.findBySlug(slug).isPresent()) {
                slug = limit(baseSlug, 240) + "-" + System.currentTimeMillis();
            }
            product.setSlug(slug);
        } else {
            String normalizedSlug = toSlug(product.getSlug());
            if (productRepository.findBySlug(normalizedSlug).isPresent()) {
                throw new IllegalArgumentException("Slug sản phẩm đã tồn tại");
            }
            product.setSlug(normalizedSlug);
        }

        if (product.getWarrantyMonths() == null) {
            product.setWarrantyMonths(12);
        }
        if (product.getIsActive() == null) {
            product.setIsActive(true);
        }
        if (product.getIsFeatured() == null) {
            product.setIsFeatured(false);
        }
        if (product.getThumbnailUrl() != null) {
            product.setThumbnailUrl(product.getThumbnailUrl().isBlank() ? null : product.getThumbnailUrl().trim());
        }

        Product saved = productRepository.save(product);
        if (businessAudit != null) businessAudit.stock(saved.getId(), null, 0, saved.getStockQuantity(), "INITIAL");
        return saved;
    }

    private void syncSpecifications(
            Product product,
            List<String> keys,
            List<String> names,
            List<String> values,
            List<String> units,
            List<String> groups) {

        specificationRepository.deleteByProductId(product.getId());
        specificationRepository.flush();

        Set<String> seenKeys = new HashSet<>();
        List<ProductSpecification> toSave = new ArrayList<>();
        int sortOrder = 1;

        for (int i = 0; i < keys.size(); i++) {
            String rawKey = safeGet(keys, i);
            String rawName = safeGet(names, i);
            String rawValue = safeGet(values, i);
            String rawUnit = safeGet(units, i);
            String rawGroup = safeGet(groups, i);

            if (rawKey.isEmpty() || rawName.isEmpty() || rawValue.isEmpty()) {
                continue;
            }
            String normalizedKey = rawKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_");
            if (normalizedKey.length() > 100) {
                normalizedKey = normalizedKey.substring(0, 100);
            }
            if (normalizedKey.isEmpty() || !seenKeys.add(normalizedKey)) {
                continue;
            }

            SpecificationRules.validate(product.getCategory().getCode(),normalizedKey,rawValue);
            ProductSpecification spec = new ProductSpecification();
            spec.setProduct(product);
            spec.setSpecKey(normalizedKey);
            spec.setSpecName(limit(rawName, 150));
            spec.setSpecValue(limit(rawValue, 255));
            spec.setSpecUnit(rawUnit.isEmpty() ? null : limit(rawUnit, 50));
            spec.setSpecGroup(rawGroup.isEmpty() ? null : limit(rawGroup, 100));
            spec.setIsFilterable(Set.of("socket", "ram_type", "form_factor", "supported_form_factors",
                    "vram", "capacity_gb", "psu_wattage", "chipset", "interface", "cooler_type").contains(normalizedKey));
            spec.setSortOrder(sortOrder++);
            toSave.add(spec);
        }

        if (!toSave.isEmpty()) {
            specificationRepository.saveAll(toSave);
        }
    }

    private void syncImages(Product product, List<String> galleryUrls) {
        imageRepository.deleteByProductId(product.getId());
        imageRepository.flush();

        LinkedHashSet<String> orderedUrls = new LinkedHashSet<>();
        // An explicitly empty gallery clears every image row; the thumbnail remains a separate field.
        boolean hasGallery = galleryUrls.stream().anyMatch(url -> url != null && !url.isBlank());
        if (hasGallery && product.getThumbnailUrl() != null && !product.getThumbnailUrl().isBlank()) {
            orderedUrls.add(product.getThumbnailUrl().trim());
        }
        for (String url : galleryUrls) {
            if (url != null && !url.isBlank()) {
                orderedUrls.add(AdminInput.imageUrl(url));
            }
        }

        List<ProductImage> images = new ArrayList<>();
        int order = 1;
        for (String url : orderedUrls) {
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setImageUrl(url);
            img.setIsPrimary(order == 1);
            img.setSortOrder(order++);
            images.add(img);
        }
        if (!images.isEmpty()) {
            imageRepository.saveAll(images);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Integer id) {
        if (id == null || id <= 0) {
            throw new NotFoundException("Không tìm thấy sản phẩm");
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> getProductList(String keyword, Pageable pageable) {
        return productRepository.findByNameContaining(keyword == null ? "" : keyword.trim(), pageable);
    }

    @Override
    @Transactional
    public void toggleProductStatus(Integer id) {
        Product product = productRepository.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
        product.setIsActive(!Boolean.TRUE.equals(product.getIsActive()));
        productRepository.save(product);
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Thông tin sản phẩm không được để trống");
        }
        AdminInput.length(product.getSku(), 100, "Mã SKU");
        AdminInput.length(product.getSlug(), 255, "Slug sản phẩm");
        AdminInput.length(product.getShortSpecs(), 500, "Thông số tóm tắt");
        AdminInput.money(product.getPrice(), "Giá bán");
        AdminInput.money(product.getOriginalPrice(), "Giá gốc");
        product.setThumbnailUrl(AdminInput.imageUrl(product.getThumbnailUrl()));

        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        if (product.getName().trim().length() < 3) {
            throw new IllegalArgumentException("Tên sản phẩm phải có ít nhất 3 ký tự");
        }
        if (product.getName().length() > 255) {
            throw new IllegalArgumentException("Tên sản phẩm không được vượt quá 255 ký tự");
        }

        if (product.getPrice() == null) {
            throw new IllegalArgumentException("Giá sản phẩm không được để trống");
        }
        if (product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá sản phẩm phải lớn hơn 0");
        }
        if (product.getPrice().compareTo(new BigDecimal("999999999999.99")) > 0) {
            throw new IllegalArgumentException("Giá sản phẩm quá lớn");
        }

        if (product.getOriginalPrice() != null && product.getOriginalPrice().compareTo(product.getPrice()) < 0) {
            throw new IllegalArgumentException("Giá gốc phải lớn hơn hoặc bằng giá bán");
        }

        if (product.getStockQuantity() == null) {
            throw new IllegalArgumentException("Số lượng tồn kho không được để trống");
        }
        if (product.getStockQuantity() < 0) {
            throw new IllegalArgumentException("Số lượng tồn kho không được nhỏ hơn 0");
        }
        if (product.getStockQuantity() > 999999) {
            throw new IllegalArgumentException("Số lượng tồn kho quá lớn");
        }

        if (product.getWarrantyMonths() != null && product.getWarrantyMonths() < 0) {
            throw new IllegalArgumentException("Thời gian bảo hành phải lớn hơn hoặc bằng 0");
        }

        if (product.getCategory() == null || product.getCategory().getId() == null) {
            throw new IllegalArgumentException("Danh mục sản phẩm không được để trống");
        }

        if (product.getBrand() == null || product.getBrand().getId() == null) {
            throw new IllegalArgumentException("Thương hiệu sản phẩm không được để trống");
        }

        if (product.getThumbnailUrl() != null && product.getThumbnailUrl().length() > 500) {
            throw new IllegalArgumentException("URL ảnh không được vượt quá 500 ký tự");
        }
    }

    private String safeGet(List<String> list, int index) {
        if (list == null || index < 0 || index >= list.size() || list.get(index) == null) {
            return "";
        }
        return list.get(index).trim();
    }

    private String limit(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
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
            return "product-" + System.currentTimeMillis();
        }
        return normalized.length() > 255 ? normalized.substring(0, 255) : normalized;
    }
}
