package com.group4.ecommerceplatform.controllers.admin;
import com.group4.ecommerceplatform.services.competitive.PromotionService;
import com.group4.ecommerceplatform.services.competitive.SmartRecommendationService;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;

@Controller
@RequestMapping("/admin/competitive")
public class CompetitiveAdminController {
    private final PromotionService promos;private final SmartRecommendationService smart;private final CurrentUserHelper current;
    public CompetitiveAdminController(PromotionService promos,SmartRecommendationService smart,CurrentUserHelper current){this.promos=promos;this.smart=smart;this.current=current;}
    @GetMapping public String list(Model m){
        m.addAttribute("title","Chiến dịch cạnh tranh");m.addAttribute("campaigns",promos.list(true));
        m.addAttribute("products",smart.options().values().stream().flatMap(Collection::stream).toList());return "admin/pages/competitive";
    }
    @PostMapping public String create(@RequestParam String kind,@RequestParam int productId,@RequestParam String title,@RequestParam BigDecimal step,@RequestParam(defaultValue="1") int target,@RequestParam BigDecimal floor,@RequestParam int quota,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,RedirectAttributes f){
        try{if(!current.isAdmin())throw new IllegalArgumentException("Không có quyền.");promos.create(kind,productId,title,step,target,floor,quota,start,end);f.addFlashAttribute("successMessage","Đã tạo chiến dịch.");}
        catch(RuntimeException e){f.addFlashAttribute("errorMessage",e instanceof IllegalArgumentException?e.getMessage():"Không thể tạo chiến dịch.");}return "redirect:/admin/competitive";
    }
    @PostMapping("/{id}/toggle") public String toggle(@PathVariable int id,RedirectAttributes f){
        try{if(!current.isAdmin())throw new IllegalArgumentException("Không có quyền.");promos.toggle(id);f.addFlashAttribute("successMessage","Đã cập nhật chiến dịch.");}catch(RuntimeException e){f.addFlashAttribute("errorMessage","Không thể cập nhật.");}return "redirect:/admin/competitive";
    }
}
