package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.BrandRepository;
import com.group4.ecommerceplatform.services.admin.CategoryService;
import com.group4.ecommerceplatform.services.admin.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/products")
public class ProductController {

    @Autowired
    @Qualifier("adminProductService")
    private ProductService productService;

    @Autowired
    @Qualifier("adminCategoryService")
    private CategoryService categoryService;

    @Autowired
    private BrandRepository brandRepository;

    @InitBinder("product")
    public void initProductBinder(WebDataBinder binder) {
        binder.setAllowedFields(
                "name", "sku", "slug", "url", "thumbnailUrl",
                "category", "brand", "originalPrice", "price",
                "stockQuantity", "expectedStockQuantity", "stockReason", "warrantyMonths", "shortSpecs",
                "description", "isActive", "isFeatured"
        );
    }

    @GetMapping
    public String getProductListPage(Model model,
                                     @RequestParam(value = "keyword", required = false) String keyword,
                                     @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                                     @RequestParam(value = "size", required = false, defaultValue = "10") int size) {
        String trimmed = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Pageable pageable = PageRequest.of(0, safeSize, Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> productPage = productService.getProductList(trimmed, pageable);
        safePage = Math.min(safePage, Math.max(1, productPage.getTotalPages()));
        if (safePage > 1) {
            productPage = productService.getProductList(trimmed, PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "id")));
        }

        model.addAttribute("title", "Quản lý sản phẩm");
        model.addAttribute("productList", productPage.getContent());
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalItems", productPage.getTotalElements());
        model.addAttribute("keyword", trimmed);
        model.addAttribute("size", safeSize);
        return "admin/pages/product-list";
    }

    @GetMapping("/create")
    public String getProductCreatePage(Model model) {
        List<Category> categoryList = categoryService.getAllCategories();
        List<Brand> brandList = brandRepository.findByIsActiveTrueOrderByNameAsc();
        model.addAttribute("title", "Thêm linh kiện mới");
        if (!model.containsAttribute("product")) {
            model.addAttribute("product", new Product());
        }
        model.addAttribute("categoryList", categoryList);
        model.addAttribute("brandList", brandList);
        return "admin/pages/product-create";
    }

    @PostMapping
    public String createProduct(
            @ModelAttribute("product") Product product,
            @RequestParam MultiValueMap<String, String> details,
            RedirectAttributes redirectAttributes) {
        try {
            product.setId(null);
            productService.saveProductWithDetails(product, details.get("specKeys"), details.get("specNames"),
                    details.get("specValues"), details.get("specUnits"), details.get("specGroups"), details.get("galleryUrls"));
            redirectAttributes.addFlashAttribute("successMessage", "Thêm linh kiện thành công");
            return "redirect:/admin/products";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("product", product);
            return "redirect:/admin/products/create";
        }
    }

    @GetMapping("/detail/{id}")
    public String getProductUpdatePage(Model model, @PathVariable("id") Integer id) {
        Product product = productService.getProductById(id);
        List<Category> categoryList = categoryService.getAllCategories();
        List<Brand> brandList = brandRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        model.addAttribute("title", "Cập nhật linh kiện");
        model.addAttribute("categoryList", categoryList);
        model.addAttribute("brandList", brandList);
        model.addAttribute("product", product);
        return "admin/pages/product-detail";
    }

    @PostMapping("/update/{id}")
    public String updateProduct(
            @PathVariable("id") Integer id,
            @ModelAttribute("product") Product product,
            @RequestParam MultiValueMap<String, String> details,
            RedirectAttributes redirectAttributes) {
        try {
            product.setId(id);
            if (product.getExpectedStockQuantity() == null) throw new IllegalArgumentException("Vui lòng tải lại trang cập nhật tồn kho");
            productService.saveProductWithDetails(product, details.get("specKeys"), details.get("specNames"),
                    details.get("specValues"), details.get("specUnits"), details.get("specGroups"), details.get("galleryUrls"));
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật linh kiện thành công");
            return "redirect:/admin/products";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/products/detail/" + id;
        }
    }

    @PostMapping("/toggle/{id}")
    public String toggleProductStatus(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            productService.toggleProductStatus(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái hiển thị sản phẩm");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/products";
    }
}
