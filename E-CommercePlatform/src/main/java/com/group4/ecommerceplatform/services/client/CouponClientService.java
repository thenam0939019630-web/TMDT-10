package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.dto.CouponApplyResultDto;
import com.group4.ecommerceplatform.entities.Coupon;

import java.math.BigDecimal;
import java.util.List;

public interface CouponClientService {

    CouponApplyResultDto previewCoupon(String couponCode, BigDecimal subtotal);

    ConsumedCoupon consumeCouponForOrder(String couponCode, BigDecimal subtotal);

    CouponApplyResultDto previewCouponForCart(String couponCode, BigDecimal subtotal, Integer userId, List<QuoteCodec.Line> lines);
    ConsumedCoupon consumeCouponForCart(String couponCode, BigDecimal subtotal, Integer userId, List<QuoteCodec.Line> lines);

    void releaseCouponUsage(Integer couponId);

    List<Coupon> getAvailableCoupons();

    record ConsumedCoupon(Coupon coupon, BigDecimal discountAmount, BigDecimal finalPrice) {}
}
