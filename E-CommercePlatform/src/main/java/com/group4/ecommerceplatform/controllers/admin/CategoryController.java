package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.services.admin.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/categories")
public class CategoryController {

    @Autowired
    @Qualifier("adminCategoryService")
    private CategoryService categoryService;

    @InitBinder("category")
    public void initCategoryBinder(WebDataBinder binder) {
        binder.setAllowedFields("name", "code", "slug", "description", "icon", "displayOrder", "isActive");
    }

    @GetMapping("/create")
    public String getCreateCategoryPage(Model model) {
        model.addAttribute("title", "Tạo danh mục");
        if (!model.containsAttribute("category")) {
            model.addAttribute("category", new Category());
        }
        return "admin/pages/category-create";
    }

    @GetMapping
    public String getCategoryListPage(Model model) {
        List<Category> categoryList = categoryService.getAllCategories();
        model.addAttribute("title", "Danh mục sản phẩm");
        model.addAttribute("categoryList", categoryList);
        return "admin/pages/category-list";
    }

    @GetMapping("/detail/{id}")
    public String getCategoryDetailPage(@PathVariable("id") Integer id, Model model) {
        Category category = categoryService.getCategoryById(id);
        model.addAttribute("title", "Cập nhật danh mục");
        model.addAttribute("category", category);
        return "admin/pages/category-detail";
    }

    @PostMapping("/update/{id}")
    public String updateCategory(@ModelAttribute("category") Category category,
                                 @PathVariable("id") Integer id,
                                 RedirectAttributes redirectAttributes) {
        try {
            category.setId(id);
            categoryService.updateCategory(category);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật danh mục thành công");
            return "redirect:/admin/categories";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/categories/detail/" + id;
        }
    }

    @PostMapping
    public String createCategory(@ModelAttribute("category") Category category, RedirectAttributes redirectAttributes) {
        try {
            category.setId(null);
            categoryService.saveCategory(category);
            redirectAttributes.addFlashAttribute("successMessage", "Tạo danh mục thành công");
            return "redirect:/admin/categories";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("category", category);
            return "redirect:/admin/categories/create";
        }
    }

    @PostMapping("/toggle/{id}")
    public String toggleCategory(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.toggleCategoryStatus(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái danh mục");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/delete/{id}")
    public String deleteCategory(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa danh mục");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/categories";
    }
}
