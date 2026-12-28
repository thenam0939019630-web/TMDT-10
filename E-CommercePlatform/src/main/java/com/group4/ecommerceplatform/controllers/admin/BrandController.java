package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.services.admin.BrandService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/brands")
public class BrandController {

    @Autowired
    @Qualifier("adminBrandService")
    private BrandService brandService;

    @InitBinder("brand")
    public void initBrandBinder(WebDataBinder binder) {
        binder.setAllowedFields("name", "slug", "logoUrl", "description", "isActive");
    }

    @GetMapping
    public String getBrandList(Model model) {
        model.addAttribute("title", "Quản lý thương hiệu");
        model.addAttribute("brandList", brandService.getAllBrands());
        return "admin/pages/brand-list";
    }

    @GetMapping("/create")
    public String getCreateBrandPage(Model model) {
        model.addAttribute("title", "Thêm thương hiệu");
        if (!model.containsAttribute("brand")) {
            model.addAttribute("brand", new Brand());
        }
        model.addAttribute("isEdit", false);
        return "admin/pages/brand-form";
    }

    @PostMapping
    public String createBrand(@ModelAttribute("brand") Brand brand, RedirectAttributes redirectAttributes) {
        try {
            brand.setId(null);
            brandService.saveBrand(brand);
            redirectAttributes.addFlashAttribute("successMessage", "Tạo thương hiệu thành công");
            return "redirect:/admin/brands";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("brand", brand);
            return "redirect:/admin/brands/create";
        }
    }

    @GetMapping("/detail/{id}")
    public String getEditBrandPage(@PathVariable("id") Integer id, Model model) {
        Brand brand = brandService.getBrandById(id);
        model.addAttribute("title", "Cập nhật thương hiệu");
        model.addAttribute("brand", brand);
        model.addAttribute("isEdit", true);
        return "admin/pages/brand-form";
    }

    @PostMapping("/update/{id}")
    public String updateBrand(@PathVariable("id") Integer id,
                              @ModelAttribute("brand") Brand brand,
                              RedirectAttributes redirectAttributes) {
        try {
            brand.setId(id);
            brandService.saveBrand(brand);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thương hiệu thành công");
            return "redirect:/admin/brands";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/brands/detail/" + id;
        }
    }

    @PostMapping("/toggle/{id}")
    public String toggleBrand(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            brandService.toggleBrandStatus(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thay đổi trạng thái thương hiệu");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/brands";
    }

    @PostMapping("/delete/{id}")
    public String deleteBrand(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            brandService.deleteBrand(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa thương hiệu");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/brands";
    }
}
