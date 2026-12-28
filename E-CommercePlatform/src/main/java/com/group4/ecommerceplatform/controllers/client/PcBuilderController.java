package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.dto.PcBuildSaveRequestDto;
import com.group4.ecommerceplatform.dto.PcBuildSelectionItemDto;
import com.group4.ecommerceplatform.entities.PcBuild;
import com.group4.ecommerceplatform.entities.PcBuildItem;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.PcBuilderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/pc-builder")
public class PcBuilderController {

    @Autowired
    private PcBuilderService pcBuilderService;

    @Autowired
    @Qualifier("clientCartService")
    private CartService cartService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping
    public String showPcBuilder(
            @RequestParam(value = "buildId", required = false) Integer buildId,
            Model model) {
        List<PcBuilderService.SlotDefinition> slots = pcBuilderService.getSlotDefinitions();
        Map<String, List<Product>> catalogBySlots = pcBuilderService.getCatalogBySlots();

        model.addAttribute("slots", slots);
        model.addAttribute("catalogBySlots", catalogBySlots);

        Integer userId = currentUserHelper.getCurrentUserId();
        model.addAttribute("isAuthenticated", userId != null);

        Map<String, Integer> preselectedProductIds = new LinkedHashMap<>();
        Map<String, Integer> preselectedQuantities = new LinkedHashMap<>();
        if (buildId != null && userId != null) {
            PcBuild existing = pcBuilderService.getUserBuildDetail(buildId, userId);
            model.addAttribute("loadedBuild", existing);
            for (PcBuildItem item : existing.getItems()) {
                if (item.getProduct() != null) {
                    preselectedProductIds.put(item.getSlotType(), item.getProduct().getId());
                    preselectedQuantities.put(item.getSlotType(), item.getQuantity());
                }
            }
        }
        model.addAttribute("preselectedProductIds", preselectedProductIds);
        model.addAttribute("preselectedQuantities", preselectedQuantities);

        return "client/pc-builder";
    }

    @PostMapping("/check-compatibility")
    @ResponseBody
    public ResponseEntity<?> checkCompatibility(@RequestBody(required = false) Map<String, List<PcBuildSelectionItemDto>> payload) {
        try {
            List<PcBuildSelectionItemDto> items = payload != null ? payload.get("items") : List.of();
            CompatibilityResultDto result = pcBuilderService.evaluateSelection(items);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", ex.getMessage()
            ));
        }
    }

    @PostMapping("/save")
    @ResponseBody
    public ResponseEntity<?> saveBuild(@RequestBody(required = false) PcBuildSaveRequestDto request) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "error", "Vui lòng đăng nhập để lưu cấu hình PC"
            ));
        }
        try {
            PcBuild saved = pcBuilderService.saveBuild(userId, request);
            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("buildId", saved.getId());
            body.put("name", saved.getName());
            body.put("totalPrice", saved.getTotalPrice());
            body.put("estimatedWattage", saved.getEstimatedWattage());
            body.put("message", "Đã lưu cấu hình PC thành công!");
            return ResponseEntity.ok(body);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", ex.getMessage()
            ));
        }
    }

    @GetMapping("/my-builds")
    public String myBuilds(Model model) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        List<PcBuild> builds = pcBuilderService.getUserBuilds(userId);
        model.addAttribute("builds", builds);
        return "client/my-builds";
    }

    @PostMapping("/delete/{id}")
    public String deleteBuild(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        pcBuilderService.deleteUserBuild(id, userId);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa cấu hình PC thành công");
        return "redirect:/pc-builder/my-builds";
    }

    @PostMapping("/add-to-cart")
    @ResponseBody
    public ResponseEntity<?> addSelectionToCart(
            @RequestBody(required = false) Map<String, List<PcBuildSelectionItemDto>> payload,
            HttpSession session) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "error", "Vui lòng đăng nhập để thêm cấu hình vào giỏ hàng"
            ));
        }
        try {
            List<PcBuildSelectionItemDto> items = payload != null ? payload.get("items") : List.of();
            int added = pcBuilderService.addSelectionToCart(userId, items);
            int cartCount = cartService.getCartItemCount(userId);
            session.setAttribute("cartItemCount", cartCount);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "addedCount", added,
                    "cartItemCount", cartCount,
                    "message", "Đã thêm " + added + " linh kiện vào giỏ hàng!"
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", ex.getMessage()
            ));
        }
    }

    @PostMapping("/my-builds/{id}/add-to-cart")
    public String addSavedBuildToCart(
            @PathVariable("id") Integer id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Integer userId = currentUserHelper.getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        try {
            int added = pcBuilderService.addSavedBuildToCart(userId, id);
            session.setAttribute("cartItemCount", cartService.getCartItemCount(userId));
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm " + added + " linh kiện từ cấu hình vào giỏ hàng!");
            return "redirect:/cart";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/pc-builder/my-builds";
        }
    }
}
