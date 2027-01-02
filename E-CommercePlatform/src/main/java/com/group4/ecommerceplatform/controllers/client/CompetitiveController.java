package com.group4.ecommerceplatform.controllers.client;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.competitive.*;
import com.group4.ecommerceplatform.services.client.CartService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.*;

@Controller
@RequestMapping("/competitive")
public class CompetitiveController {
    private final PromotionService promos;
    private final PriceAlertService alerts;
    private final SmartRecommendationService smart;
    private final CurrentUserHelper current;
    private final CartService cart;
    public CompetitiveController(PromotionService promos,PriceAlertService alerts,SmartRecommendationService smart,CurrentUserHelper current,@Qualifier("clientCartService") CartService cart){
        this.promos=promos;this.alerts=alerts;this.smart=smart;this.current=current;this.cart=cart;
    }
    private int user(){Integer id=current.getCurrentUserId();if(id==null)throw new IllegalArgumentException("Vui lòng đăng nhập.");return id;}
    private void error(RedirectAttributes f,RuntimeException e){f.addFlashAttribute("errorMessage",e instanceof IllegalArgumentException?e.getMessage():"Không thể xử lý, vui lòng thử lại.");}
    @GetMapping
    public String home(Model model,@RequestParam(required=false) Integer productId){
        Integer u=current.getCurrentUserId();model.addAttribute("authenticated",u!=null);
        var campaigns=promos.list(false);model.addAttribute("campaigns",campaigns);model.addAttribute("battleCount",campaigns.stream().filter(c->"BATTLE".equals(c.kind())).count());model.addAttribute("flashCount",campaigns.stream().filter(c->"FLASH".equals(c.kind())).count());model.addAttribute("claims",u==null?List.of():promos.owned(u));
        model.addAttribute("alerts",u==null?List.of():alerts.list(u));
        model.addAttribute("products",smart.options().values().stream().flatMap(Collection::stream).toList());
        model.addAttribute("selectedProduct",productId);return "client/competitive";
    }
    @PostMapping("/join/{id}")
    public String join(@PathVariable int id,RedirectAttributes f){
        try{return "redirect:/competitive/battle/"+promos.join(id,user());}
        catch(RuntimeException e){error(f,e);return "redirect:/competitive";}
    }
    @GetMapping("/battle/{token}")
    public String battle(@PathVariable String token,Model model,RedirectAttributes f){
        try{model.addAttribute("battle",promos.view(UUID.fromString(token).toString(),current.getCurrentUserId()));return "client/competitive-battle";}
        catch(RuntimeException e){error(f,e);return "redirect:/competitive";}
    }
    @PostMapping("/battle/{token}/support")
    public String support(@PathVariable String token,RedirectAttributes f){
        try{token=UUID.fromString(token).toString();promos.support(token,user());f.addFlashAttribute("successMessage","Đã hỗ trợ thành công!");}
        catch(RuntimeException e){error(f,e);}
        try{return "redirect:/competitive/battle/"+UUID.fromString(token);}catch(RuntimeException e){return "redirect:/competitive";}
    }
    @PostMapping("/alert")
    public String watch(@RequestParam int productId,@RequestParam BigDecimal target,RedirectAttributes f){
        try{alerts.watch(user(),productId,target);f.addFlashAttribute("successMessage","Đã đăng ký cảnh báo giá.");}catch(RuntimeException e){error(f,e);}
        return "redirect:/competitive#alerts";
    }
    @PostMapping("/alert/{id}/cancel")
    public String cancel(@PathVariable long id,RedirectAttributes f){
        try{alerts.cancel(user(),id);f.addFlashAttribute("successMessage","Đã hủy theo dõi.");}catch(RuntimeException e){error(f,e);}
        return "redirect:/competitive#alerts";
    }
    @GetMapping("/combo")
    public String combo(@RequestParam(required=false) BigDecimal budget,@RequestParam(defaultValue="STUDY") String goal,Model model){
        model.addAttribute("budget",budget);model.addAttribute("goal",goal);model.addAttribute("authenticated",current.getCurrentUserId()!=null);
        if(budget!=null)try{model.addAttribute("results",smart.combos(budget,goal));}catch(IllegalArgumentException e){model.addAttribute("errorMessage",e.getMessage());}
        return "client/competitive-combo";
    }
    @PostMapping("/combo/cart")
    public String addCombo(@RequestParam int cpu,@RequestParam int mb,@RequestParam int ram,@RequestParam BigDecimal budget,HttpSession session,RedirectAttributes f){
        try{int u=user();smart.addCombo(u,cpu,mb,ram,budget);session.setAttribute("cartItemCount",cart.getCartItemCount(u));return "redirect:/cart";}
        catch(RuntimeException e){error(f,e);return "redirect:/competitive/combo";}
    }
    public record UpgradeField(String slot, String param, boolean required,
                               List<SmartRecommendationService.Part> parts, Integer selected) {}
    @GetMapping("/upgrade")
    public String upgrade(@RequestParam(required=false) Integer cpu,@RequestParam(required=false) Integer mb,@RequestParam(required=false) Integer ram,@RequestParam(required=false) Integer psu,@RequestParam(required=false) Integer pcCase,@RequestParam(required=false) Integer gpu,@RequestParam(required=false) Integer cooler,@RequestParam(required=false) BigDecimal budget,@RequestParam(defaultValue="GAMING") String goal,Model model){
        Map<String,Integer> selected=new LinkedHashMap<>();
        selected.put("CPU",cpu);selected.put("MAINBOARD",mb);selected.put("RAM",ram);selected.put("PSU",psu);selected.put("CASE",pcCase);selected.put("GPU",gpu);selected.put("COOLER",cooler);
        var options=smart.options();
        var fields=selected.entrySet().stream().map(entry -> {
            String slot=entry.getKey();
            String param=switch(slot){
                case "MAINBOARD" -> "mb";
                case "CASE" -> "pcCase";
                default -> slot.toLowerCase(Locale.ROOT);
            };
            return new UpgradeField(slot,param,!Set.of("GPU","COOLER").contains(slot),
                    options.getOrDefault(slot,List.of()),entry.getValue());
        }).toList();
        model.addAttribute("upgradeFields",fields);
        model.addAttribute("selected",selected);model.addAttribute("options",options);model.addAttribute("budget",budget);model.addAttribute("goal",goal);
        model.addAttribute("authenticated",current.getCurrentUserId()!=null);
        if(budget!=null)try{model.addAttribute("results",smart.upgrade(selected,budget,goal));}catch(IllegalArgumentException e){model.addAttribute("errorMessage",e.getMessage());}
        return "client/competitive-upgrade";
    }
}
