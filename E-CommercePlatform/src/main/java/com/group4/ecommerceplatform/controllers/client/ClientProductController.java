package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.BrandRepository;
import com.group4.ecommerceplatform.repositories.CategoryRepository;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.ProductService;
import com.group4.ecommerceplatform.services.client.ReviewService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.Collectors;

@Controller
public class ClientProductController {

    @Autowired
    @Qualifier("clientProductService")
    private ProductService productService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private CartService cartService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping("/")
    public String homePage(Model model, HttpSession session) {
        syncAuthenticatedUser(model, session);

        List<Category> categories = categoryRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
        List<Brand> brands = brandRepository.findByIsActiveTrueOrderByNameAsc();
        List<Product> featuredProducts = productService.getFeaturedProducts(8);

        List<Integer> featuredIds = featuredProducts.stream()
                .map(Product::getId)
                .collect(Collectors.toList());

        model.addAttribute("categories", categories);
        model.addAttribute("brands", brands);
        model.addAttribute("featuredProducts", featuredProducts);
        model.addAttribute("productRatings", reviewService.getAverageRatingsForProducts(featuredIds));
        model.addAttribute("productReviewCounts", reviewService.getReviewCountsForProducts(featuredIds));

        return "client/home";
    }

    @GetMapping("/products")
    public String showProducts(
            Model model,
            HttpSession session,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "12") int size,
            @RequestParam(value = "category", required = false) Integer categoryId,
            @RequestParam(value = "brand", required = false) Integer brandId,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "sort", defaultValue = "newest") String sort,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(required=false) String specKey,@RequestParam(required=false) String specValue) {

        syncAuthenticatedUser(model, session);

        int safePage = Math.max(1, page);
        int safeSize = Math.min(48, Math.max(1, size));
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);

        String trimmedSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String safeSort = sanitizeSort(sort);
        Page<Product> productPage;
        try{
            productPage=productService.filterProducts(categoryId,brandId,minPrice,maxPrice,trimmedSearch,safeSort,pageable,specKey,specValue);
        }catch(IllegalArgumentException ex){
            model.addAttribute("filterError",ex.getMessage());
            productPage=Page.empty(PageRequest.of(0,safeSize));
        }
        model.addAttribute("specKey",specKey);
        model.addAttribute("specValue",specValue);

        List<Category> categories = categoryRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
        List<Brand> brands = brandRepository.findByIsActiveTrueOrderByNameAsc();

        model.addAttribute("categories", categories);
        model.addAttribute("brands", brands);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentPage", productPage.getNumber() + 1);
        model.addAttribute("size", safeSize);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalItems", productPage.getTotalElements());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("brandId", brandId);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sort", safeSort);
        model.addAttribute("search", trimmedSearch);

        List<Integer> productIds = productPage.getContent().stream()
                .map(Product::getId)
                .collect(Collectors.toList());

        Map<Integer, Double> ratings = reviewService.getAverageRatingsForProducts(productIds);
        Map<Integer, Long> reviewCounts = reviewService.getReviewCountsForProducts(productIds);

        model.addAttribute("productRatings", ratings);
        model.addAttribute("productReviewCounts", reviewCounts);

        return "client/products";
    }

    @GetMapping("/products/{id}")
    public String showProductDetail(
            Model model,
            HttpSession session,
            @PathVariable("id") Integer id) {

        syncAuthenticatedUser(model, session);

        Product product = productService.getProductById(id);
        model.addAttribute("product", product);

        if (product.getCategory() != null) {
            Pageable pageable = PageRequest.of(0, 24);
            Page<Product> relatedPage = productService.getProductsByCategory(
                    product.getCategory().getId(),
                    pageable
            );
            model.addAttribute("relatedProducts",
                    relatedPage.getContent().stream()
                            .filter(p -> !p.getId().equals(id) && p.getStockQuantity() != null && p.getStockQuantity() > 0)
                            .sorted(java.util.Comparator.comparing(p -> p.getPrice().subtract(product.getPrice()).abs()))
                            .limit(4)
                            .toList()
            );
        }

        return "client/product-detail";
    }

    private void syncAuthenticatedUser(Model model, HttpSession session) {
        User user = currentUserHelper.getCurrentUser().orElse(null);
        if (user != null) {
            model.addAttribute("currentUser", user);
            session.setAttribute("user", user);
            session.setAttribute("userId", user.getId());
            session.setAttribute("userName", user.getFullName());
            session.setAttribute("userRole", user.getRole());
            session.setAttribute("cartItemCount", cartService.getCartItemCount(user.getId()));
        } else {
            session.removeAttribute("user");
            session.removeAttribute("userId");
            session.removeAttribute("userName");
            session.removeAttribute("userRole");
            session.setAttribute("cartItemCount", 0);
        }
    }

    private String sanitizeSort(String sort) {
        if (sort == null) {
            return "newest";
        }
        return switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "price_asc", "price_desc", "name_asc", "featured", "newest", "updated" -> sort.trim().toLowerCase(Locale.ROOT);
            default -> "newest";
        };
    }
}
