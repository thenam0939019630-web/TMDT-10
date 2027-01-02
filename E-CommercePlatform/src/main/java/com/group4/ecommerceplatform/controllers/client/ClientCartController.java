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
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class ClientCartController {
    @Autowired
    private com.group4.ecommerceplatform.services.client.CheckoutCoordinator checkoutCoordinator;
    @Autowired
    private com.group4.ecommerceplatform.services.client.AddressBook addressBook;
    @Autowired private com.group4.ecommerceplatform.services.client.CheckoutQuotes quotes;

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
        model.addAttribute("shippingFee", quotes==null?BigDecimal.ZERO:quotes.fee());
        model.addAttribute("itemCount", itemCount);

        // Cập nhật số lượng giỏ hàng trong session
        updateCartCountInSession(session, userId);

        return "client/cart";
    }

    @PostMapping(value = "/add", params = "quick")
    public ResponseEntity<?> quickAdd(@RequestParam("productId") Integer productId, HttpSession session) {
        Integer userId = getCurrentUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Vui lòng đăng nhập để tiếp tục"));
        }
        try {
            cartService.addProductToCart(userId, productId, 1);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
        updateCartCountInSession(session, userId);
        return ResponseEntity.ok(Map.of("count", session.getAttribute("cartItemCount")));
    }

    @PostMapping(value = "/add", params = "!quick")
    public String addToCart(
            @RequestParam(value = "buyNow", defaultValue = "false") boolean buyNow,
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
            updateCartCountInSession(session, userId);
            if (buyNow) return "redirect:/cart/checkout";
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng");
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
        model.addAttribute("shippingFee", quotes==null?BigDecimal.ZERO:quotes.fee());
        model.addAttribute("itemCount", itemCount);
        model.addAttribute("availableCoupons", couponClientService.getAvailableCoupons());
        model.addAttribute("savedAddress", currentUser != null ? currentUser.getAddress() : null);
        model.addAttribute("savedPhone", currentUser != null ? currentUser.getPhone() : null);

        var addresses=addressBook==null?java.util.List.<com.group4.ecommerceplatform.services.client.AddressBook.Entry>of():addressBook.list(userId);
        model.addAttribute("addresses",addresses);
        addresses.stream().filter(com.group4.ecommerceplatform.services.client.AddressBook.Entry::isDefault).findFirst().ifPresent(a->{
            model.addAttribute("savedAddress",a.address());model.addAttribute("savedPhone",a.phone());
        });
        String nonce=java.util.UUID.randomUUID().toString();
        model.addAttribute("checkoutToken", nonce);
        model.addAttribute("quoteToken", quotes==null?"":quotes.issue(userId,nonce,cartItems,null,BigDecimal.ZERO));
        model.addAttribute("bankAvailable", bank != null && bank.available());
        return "client/checkout";
    }

    /**
     * API kiểm tra và tính giảm giá mã coupon theo tổng giỏ hàng hiện tại của user
     */
    @PostMapping("/checkout/apply-coupon")
    @ResponseBody
    public CouponApplyResultDto applyCoupon(@RequestParam(value = "couponCode", required = false) String couponCode,
                                            @RequestParam(value="checkoutToken",required=false) String nonce,
                                            @RequestParam(value="baseQuote",required=false) String baseQuote,
                                            HttpSession session) {
        Integer userId = getCurrentUserId(session);
        if (userId == null) {
            return CouponApplyResultDto.invalid(couponCode, BigDecimal.ZERO, "Vui lòng đăng nhập để áp dụng mã giảm giá");
        }
        BigDecimal cartTotal = cartService.calculateCartTotal(userId);
        if (cartTotal == null || cartTotal.signum() <= 0) {
            return CouponApplyResultDto.invalid(couponCode, BigDecimal.ZERO, "Giỏ hàng trống");
        }
        var result=com.group4.ecommerceplatform.services.competitive.CompetitiveRules.special(couponCode)
                ?couponClientService.previewCouponForCart(couponCode,cartTotal,userId,cartService.getCartItems(userId).stream().map(i->new com.group4.ecommerceplatform.services.client.QuoteCodec.Line(i.getProductId(),i.getQuantity(),i.getProduct().getPrice())).toList())
                :couponClientService.previewCoupon(couponCode, cartTotal);
        if (result.isValid() && quotes!=null && nonce!=null) {
            try {
                var items=cartService.getCartItems(userId);
                quotes.verifyCart(baseQuote,userId,nonce,items,null,BigDecimal.ZERO);
                result.setQuoteToken(quotes.issue(userId,nonce,items,result.getCode(),result.getDiscountAmount()));
            }catch(RuntimeException ex){return CouponApplyResultDto.invalid(couponCode,cartTotal,ex.getMessage());}
        }
        return result;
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
            @RequestParam("checkoutToken") String checkoutToken,
            @RequestParam("expectedSubtotal") BigDecimal expectedSubtotal,
            @RequestParam("quoteToken") String quoteToken,
            HttpSession session, RedirectAttributes redirectAttributes) {
        Integer userId = getCurrentUserId(session);
        if (userId == null) return "redirect:/auth/login";
        if (address == null || address.trim().length() < 10) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng nhập địa chỉ giao hàng đầy đủ");
            return "redirect:/cart/checkout";
        }
        if (phone == null || !phone.matches("[+0-9() .-]{8,20}") || phone.chars().filter(Character::isDigit).count() < 8) {
            redirectAttributes.addFlashAttribute("errorMessage", "Số điện thoại không hợp lệ");
            return "redirect:/cart/checkout";
        }
        try {
            paymentMethod = com.group4.ecommerceplatform.services.payment.PaymentMethods.normalize(paymentMethod);
            if ("BANK_TRANSFER".equals(paymentMethod) && (bank == null || !bank.available())) throw new IllegalStateException("VietQR chưa được cấu hình");
            var result = checkoutCoordinator.placeQuoted(userId, checkoutToken, paymentMethod, address.trim(), phone, note, couponCode, expectedSubtotal, quoteToken);
            Order order = result.order();
            updateCartCountInSession(session, userId);
            if (result.replay()) return "redirect:/orders/" + order.getId();
            if (order.isBankTransfer()) return "redirect:/payment/bank-transfer/" + order.getId();
            redirectAttributes.addFlashAttribute("successMessage", "Đặt hàng thành công! Mã đơn hàng: " + order.getOrderCode());
            return "redirect:/orders?success=true&orderCode=" + order.getOrderCode();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể đặt hàng: " + e.getMessage());
            return "redirect:/cart/checkout";
        }
    }

    // Compatibility for legacy unit callers; HTTP requests must supply the form token.
    public String proceedCheckout(String address, String phone, String note, String paymentMethod,
            String couponCode, HttpSession session, RedirectAttributes redirectAttributes) {
        return proceedCheckout(address, phone, note, paymentMethod, couponCode,
                java.util.UUID.randomUUID().toString(), BigDecimal.ZERO, "", session, redirectAttributes);
    }

    @PostMapping("/checkout")
    public String checkout() {
        return "redirect:/cart/checkout";
    }

    // ==================== Private Helper Methods ====================

    private boolean blank(String value) { return value == null || value.isBlank(); }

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
