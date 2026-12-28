package com.group4.ecommerceplatform.services.admin;

import com.group4.ecommerceplatform.entities.Coupon;

import java.util.List;

public interface CouponService {
    List<Coupon> getAllCoupons();
    Coupon getCouponById(Integer id);
    Coupon saveCoupon(Coupon coupon);
    void toggleCouponStatus(Integer id);
}
