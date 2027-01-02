package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.CouponApplyResultDto;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import com.group4.ecommerceplatform.services.client.OrderService;
import com.group4.ecommerceplatform.bank.BankConfig;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/cart")
public class ClientCartController {
    private final java.util.Set<Integer> activeCheckouts = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @Autowired
    @Qualifier("clientCartService")
    private CartService cartService;

    @Autowired
    private BankConfig bank;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CouponClientService couponClientService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping
    public String viewCart(Model model, HttpSession session) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        List<CartProduct> cartItems = cartService.getCartItems(userId);
        BigDecimal cartTotal = cartService.calculateCartTotal(userId);
        int itemCount = cartService.getCartItemCount(userId);

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartTotal", cartTotal);
        model.addAttribute("itemCount", itemCount);

        // Cập nhật số lượng giỏ hàng trong session
        updateCartCountInSession(session, userId);

        return "client/cart";
    }

    @PostMapping("/add")
    public String addToCart(
            @RequestParam("productId") Integer productId,
            @RequestParam(value = "quantity", defaultValue = "1") Integer quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes,
            @RequestHeader(value = "Referer", required = false) String referer) {

        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng đăng nhập để thêm sản phẩm vào giỏ hàng");
            return "redirect:/auth/login";
        }

        try {
            cartService.addProductToCart(userId, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng");
            // Cập nhật số lượng giỏ hàng trong session
            updateCartCountInSession(session, userId);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi thêm sản phẩm vào giỏ hàng");
        }

        String safeReferer = extractSafeLocalPath(referer);
        if (safeReferer != null) {
            return "redirect:" + safeReferer;
        }
        return "redirect:/products";
    }

    @PostMapping("/update")
    public String updateCartItem(
            @RequestParam("productId") Integer productId,
            @RequestParam("quantity") Integer quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            if (quantity <= 0) {
                cartService.removeProductFromCart(userId, productId);
                redirectAttributes.addFlashAttribute("successMessage", "Đã xóa sản phẩm khỏi giỏ hàng");
            } else {
                cartService.updateProductQuantity(userId, productId, quantity);
                redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật số lượng");
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi cập nhật giỏ hàng");
        }

        return "redirect:/cart";
    }

    @PostMapping("/remove/{productId}")
    public String removeFromCart(
            @PathVariable("productId") Integer productId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            cartService.removeProductFromCart(userId, productId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa sản phẩm khỏi giỏ hàng");
            // Cập nhật số lượng giỏ hàng trong session
            updateCartCountInSession(session, userId);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi xóa sản phẩm");
        }

        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clearCart(HttpSession session, RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            cartService.clearCart(userId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa tất cả sản phẩm trong giỏ hàng");
            // Cập nhật số lượng giỏ hàng trong session
            updateCartCountInSession(session, userId);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi xóa giỏ hàng");
        }

        return "redirect:/cart";
    }

    @GetMapping("/count")
    @ResponseBody
    public int getCartItemCount(HttpSession session) {
        Integer userId = getCurrentUserId(session);
        if (userId == null) {
            return 0;
        }
        return cartService.getCartItemCount(userId);
    }

    /**
     * Hiển thị trang thông tin đặt hàng
     */
    @GetMapping("/checkout")
    public String showCheckoutPage(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }

        List<CartProduct> cartItems = cartService.getCartItems(userId);

        if (cartItems == null || cartItems.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Giỏ hàng trống");
            return "redirect:/cart";
        }

        BigDecimal cartTotal = cartService.calculateCartTotal(userId);
        int itemCount = cartService.getCartItemCount(userId);
        User currentUser = orderService != null ? orderService.findUserById(userId) : null;
        if (currentUser == null && session.getAttribute("user") instanceof User sessionUser) {
            currentUser = sessionUser;
        }

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartTotal", cartTotal);
        model.addAttribute("itemCount", itemCount);
        model.addAttribute("availableCoupons", couponClientService.getAvailableCoupons());
        model.addAttribute("savedAddress", currentUser != null ? currentUser.getAddress() : null);
        model.addAttribute("savedPhone", currentUser != null ? currentUser.getPhone() : null);

        model.addAttribute("bankAvailable", bank != null && bank.available());
        return "client/checkout";
    }

    /**
     * API kiểm tra và tính giảm giá mã coupon theo tổng giỏ hàng hiện tại của user
     */
    @PostMapping("/checkout/apply-coupon")
    @ResponseBody
    public CouponApplyResultDto applyCoupon(@RequestParam(value = "couponCode", required = false) String couponCode,
                                            HttpSession session) {
        Integer userId = getCurrentUserId(session);
        if (userId == null) {
            return CouponApplyResultDto.invalid(couponCode, BigDecimal.ZERO, "Vui lòng đăng nhập để áp dụng mã giảm giá");
        }
        BigDecimal cartTotal = cartService.calculateCartTotal(userId);
        if (cartTotal == null || cartTotal.signum() <= 0) {
            return CouponApplyResultDto.invalid(couponCode, BigDecimal.ZERO, "Giỏ hàng trống");
        }
        return couponClientService.previewCoupon(couponCode, cartTotal);
    }

    /**
     * API endpoint để lưu địa chỉ vào session (được gọi bởi AJAX)
     */
    @PostMapping("/checkout/save-address")
    @ResponseBody
    public java.util.Map<String, Object> saveAddress(@RequestParam("address") String address, HttpSession session) {
        java.util.Map<String, Object> response = new java.util.HashMap<>();

        try {
            session.setAttribute("pendingAddress", address);
            response.put("success", true);
            response.put("message", "Đã lưu địa chỉ");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Lỗi khi lưu địa chỉ");
        }

        return response;
    }

    /**
     * Xử lý đặt hàng với thông tin địa chỉ
     */
    @PostMapping("/checkout/proceed")
    public String proceedCheckout(
            @RequestParam("address") String address,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "note", required = false) String note,
            @RequestParam(value = "paymentMethod", defaultValue = "COD") String paymentMethod,
            @RequestParam(value = "couponCode", required = false) String couponCode,
            HttpSession session,
            RedirectAttributes redirectAttributes) {


        Integer userId = getCurrentUserId(session);

        if (userId == null) {
            return "redirect:/auth/login";
        }


        // Validate address
        if (address == null || address.trim().length() < 10) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng nhập địa chỉ giao hàng đầy đủ");
            return "redirect:/cart/checkout";
        }

        if (!activeCheckouts.add(userId)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đơn hàng đang được xử lý. Vui lòng chờ.");
            return "redirect:/orders";
        }
        try {
            // Lấy thông tin giỏ hàng
            List<CartProduct> cartItems = cartService.getCartItems(userId);

            if (cartItems == null || cartItems.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Giỏ hàng trống");
                return "redirect:/cart";
            }

            // Tính tổng tiền
            BigDecimal cartTotal = cartService.calculateCartTotal(userId);

            // Lưu thông tin vào session
            session.setAttribute("pendingCartItems", cartItems);
            session.setAttribute("pendingCartTotal", cartTotal);
            session.setAttribute("pendingAddress", address.trim());
            session.setAttribute("pendingPhone", phone);
            session.setAttribute("pendingNote", note);
            session.setAttribute("pendingPaymentMethod", paymentMethod);

            // Tạo mã đơn hàng tạm thời
            String tempOrderCode = "PCG-" + java.util.UUID.randomUUID();

            // Lưu orderCode vào session
            session.setAttribute("pendingOrderCode", tempOrderCode);

            // Xử lý theo phương thức thanh toán
            if ("CASH".equalsIgnoreCase(paymentMethod) || "COD".equalsIgnoreCase(paymentMethod)) {
                // Thanh toán khi nhận hàng (COD) - tạo đơn hàng ngay
                return processCODOrder(session, redirectAttributes, userId, cartItems, cartTotal,
                                      address.trim(), phone, note, couponCode, tempOrderCode);
            } else {
                if (!"BANK_TRANSFER".equals(paymentMethod) || bank == null || !bank.available()) {
                    throw new IllegalArgumentException("Phương thức thanh toán không khả dụng");
                }
                User user = orderService.findUserById(userId);
                Order order = orderService.checkoutTransfer(user, tempOrderCode, cartItems, cartTotal,
                        address.trim(), phone, note, couponCode);
                session.setAttribute("cartItemCount", 0);
                for (String key : List.of("pendingCartItems","pendingCartTotal","pendingAddress","pendingPhone",
                        "pendingNote","pendingOrderCode","pendingPaymentMethod")) session.removeAttribute(key);
                return "redirect:/payment/bank-transfer/" + order.getId();
            }

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e instanceof IllegalArgumentException
                    ? e.getMessage() : "Không thể đặt hàng. Vui lòng kiểm tra lại giỏ hàng.");
            return "redirect:/cart/checkout";
        } finally {
            activeCheckouts.remove(userId);
        }
    }

    /**
     * Xử lý đơn hàng thanh toán tiền mặt (COD)
     */
    private String processCODOrder(HttpSession session, RedirectAttributes redirectAttributes,
                                   Integer userId, List<CartProduct> cartItems, BigDecimal cartTotal,
                                   String address, String phone, String note, String couponCode, String orderCode) {
        try {
            User user = orderService.findUserById(userId);

            orderService.createOrderFromCart(user, orderCode, cartItems, cartTotal, "COD",
                    address, phone, note, couponCode);

            // Xóa giỏ hàng
            cartService.clearCart(userId);

            // Cập nhật số lượng giỏ hàng trong session
            updateCartCountInSession(session, userId);

            // Xóa session pending
            session.removeAttribute("pendingCartItems");
            session.removeAttribute("pendingCartTotal");
            session.removeAttribute("pendingAddress");
            session.removeAttribute("pendingPhone");
            session.removeAttribute("pendingNote");
            session.removeAttribute("pendingOrderCode");
            session.removeAttribute("pendingPaymentMethod");

            // Redirect đến trang thành công
            redirectAttributes.addFlashAttribute("successMessage", "Đặt hàng thành công! Mã đơn hàng: " + orderCode);
            redirectAttributes.addFlashAttribute("orderCode", orderCode);
            redirectAttributes.addFlashAttribute("paymentMethod", "COD");
            return "redirect:/orders?success=true&orderCode=" + orderCode;

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi tạo đơn hàng: " + e.getMessage());
            return "redirect:/cart/checkout";
        }
    }

    @PostMapping("/checkout")
    public String checkout() {
        return "redirect:/cart/checkout";
    }

    // ==================== Private Helper Methods ====================

    private Integer getCurrentUserId(HttpSession session) {
        return currentUserHelper.getCurrentUserId();
    }

    private String extractSafeLocalPath(String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            java.net.URI uri = java.net.URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//")) {
                return null;
            }
            return uri.getRawQuery() != null ? path + "?" + uri.getRawQuery() : path;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
    
    private void updateCartCountInSession(HttpSession session, Integer userId) {
        if (userId != null) {
            int count = cartService.getCartItemCount(userId);
            session.setAttribute("cartItemCount", count);
        } else {
            session.setAttribute("cartItemCount", 0);
        }
    }
}
