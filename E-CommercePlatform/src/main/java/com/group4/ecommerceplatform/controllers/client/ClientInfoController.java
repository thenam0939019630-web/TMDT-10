package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.ContactFormDto;
import com.group4.ecommerceplatform.repositories.BrandRepository;
import com.group4.ecommerceplatform.repositories.CategoryRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.regex.Pattern;

@Controller
public class ClientInfoController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-.\\s]{8,20}$");

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @InitBinder("contactForm")
    void initContactBinder(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "email", "phone", "subject", "message");
    }

    @GetMapping("/about")
    public String aboutPage(Model model) {
        model.addAttribute("categoryCount", categoryRepository.count());
        model.addAttribute("brandCount", brandRepository.count());
        model.addAttribute("productCount", productRepository.count());
        return "client/about";
    }

    @GetMapping("/contact")
    public String contactPage(Model model) {
        if (!model.containsAttribute("contactForm")) {
            model.addAttribute("contactForm", new ContactFormDto());
        }
        return "client/contact";
    }

    @PostMapping("/contact")
    public String submitContact(
            @ModelAttribute("contactForm") ContactFormDto form,
            RedirectAttributes redirectAttributes) {
        String fullName = form.getFullName() == null ? "" : form.getFullName().trim();
        String email = form.getEmail() == null ? "" : form.getEmail().trim();
        String phone = form.getPhone() == null ? "" : form.getPhone().trim();
        String subject = form.getSubject() == null ? "" : form.getSubject().trim();
        String message = form.getMessage() == null ? "" : form.getMessage().trim();

        if (fullName.length() < 2 || fullName.length() > 120) {
            return failContact(form, "Vui lòng nhập họ và tên từ 2 đến 120 ký tự.", redirectAttributes);
        }
        if (email.isEmpty() || email.length() > 150 || !EMAIL_PATTERN.matcher(email).matches()) {
            return failContact(form, "Vui lòng nhập địa chỉ email hợp lệ.", redirectAttributes);
        }
        if (!phone.isEmpty() && (!PHONE_PATTERN.matcher(phone).matches()
                || phone.chars().filter(Character::isDigit).count() < 8)) {
            return failContact(form, "Số điện thoại không hợp lệ (8–20 ký tự số).", redirectAttributes);
        }
        if (subject.length() < 3 || subject.length() > 150) {
            return failContact(form, "Vui lòng nhập tiêu đề từ 3 đến 150 ký tự.", redirectAttributes);
        }
        if (message.length() < 10 || message.length() > 1000) {
            return failContact(form, "Nội dung cần tư vấn phải từ 10 đến 1000 ký tự.", redirectAttributes);
        }

        jdbc.update("insert into contact_requests(full_name,email,phone,subject,message,created_at,resolved) values(?,?,?,?,?,CURRENT_TIMESTAMP,?)",
                fullName,email,phone,subject,message,false);
        redirectAttributes.addFlashAttribute("contactSuccess", "Đã lưu yêu cầu liên hệ. Nhóm quản trị có thể xem trong hệ thống; chưa gửi email tự động.");
        return "redirect:/contact";
    }

    @GetMapping("/policies/warranty")
    public String warrantyPolicy() {
        return "client/policy-warranty";
    }

    @GetMapping("/policies/return")
    public String returnPolicy() {
        return "client/policy-return";
    }

    @GetMapping("/policies/shipping")
    public String shippingPolicy() {
        return "client/policy-shipping";
    }

    @GetMapping("/policies/privacy")
    public String privacyPolicy() { return "client/policy-privacy"; }

    private String failContact(ContactFormDto form, String error, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("contactError", error);
        redirectAttributes.addFlashAttribute("contactForm", form);
        return "redirect:/contact";
    }
}
