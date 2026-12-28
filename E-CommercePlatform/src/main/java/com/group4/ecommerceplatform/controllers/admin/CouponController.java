package com.group4.ecommerceplatform.controllers.admin;

import com.group4.ecommerceplatform.entities.Coupon;
import com.group4.ecommerceplatform.services.admin.CouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/coupons")
public class CouponController {

    @Autowired
    @Qualifier("adminCouponService")
    private CouponService couponService;

    @InitBinder("coupon")
    public void initCouponBinder(WebDataBinder binder) {
        binder.setAllowedFields(
                "code", "description", "discountType", "discountValue",
                "minOrderAmount", "maxDiscountAmount", "usageLimit",
                "startDate", "endDate", "isActive"
        );
    }

    @GetMapping
    public String getCouponList(Model model) {
        model.addAttribute("title", "Quản lý mã giảm giá");
        model.addAttribute("couponList", couponService.getAllCoupons());
        return "admin/pages/coupon-list";
    }

    @GetMapping("/create")
    public String getCreateCouponPage(Model model) {
        model.addAttribute("title", "Tạo mã giảm giá");
        if (!model.containsAttribute("coupon")) {
            Coupon c = new Coupon();
            c.setDiscountType("PERCENT");
            c.setStartDate(LocalDateTime.now().withSecond(0).withNano(0));
            c.setEndDate(LocalDateTime.now().plusMonths(1).withSecond(0).withNano(0));
            model.addAttribute("coupon", c);
        }
        model.addAttribute("isEdit", false);
        return "admin/pages/coupon-form";
    }

    @PostMapping
    public String createCoupon(@ModelAttribute("coupon") Coupon coupon, RedirectAttributes redirectAttributes) {
        try {
            coupon.setId(null);
            couponService.saveCoupon(coupon);
            redirectAttributes.addFlashAttribute("successMessage", "Tạo mã giảm giá thành công");
            return "redirect:/admin/coupons";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("coupon", coupon);
            return "redirect:/admin/coupons/create";
        }
    }

    @GetMapping("/detail/{id}")
    public String getEditCouponPage(@PathVariable("id") Integer id, Model model) {
        Coupon coupon = couponService.getCouponById(id);
        model.addAttribute("title", "Cập nhật mã giảm giá");
        model.addAttribute("coupon", coupon);
        model.addAttribute("isEdit", true);
        return "admin/pages/coupon-form";
    }

    @PostMapping("/update/{id}")
    public String updateCoupon(@PathVariable("id") Integer id,
                               @ModelAttribute("coupon") Coupon coupon,
                               RedirectAttributes redirectAttributes) {
        try {
            coupon.setId(id);
            couponService.saveCoupon(coupon);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật mã giảm giá thành công");
            return "redirect:/admin/coupons";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/coupons/detail/" + id;
        }
    }

    @PostMapping("/toggle/{id}")
    public String toggleCoupon(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            couponService.toggleCouponStatus(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái mã giảm giá");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/coupons";
    }
}
