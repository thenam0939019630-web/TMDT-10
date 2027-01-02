package com.group4.ecommerceplatform.services.admin.impl;

import com.group4.ecommerceplatform.entities.Coupon;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.CouponRepository;
import com.group4.ecommerceplatform.services.admin.CouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service("adminCouponService")
public class CouponServiceImpl implements CouponService {

    @Autowired
    private CouponRepository couponRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Coupon> getAllCoupons() {
        return couponRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream().filter(c->c.getRestrictedUserId()==null && c.getRestrictedProductId()==null && c.getPriceFloor()==null).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Coupon getCouponById(Integer id) {
        if (id == null || id <= 0) {
            throw new NotFoundException("Không tìm thấy mã giảm giá");
        }
        return couponRepository.findById(id)
                .filter(c->c.getRestrictedUserId()==null && c.getRestrictedProductId()==null && c.getPriceFloor()==null)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy mã giảm giá"));
    }

    @Override
    @Transactional
    public Coupon saveCoupon(Coupon coupon) {
        validateCoupon(coupon);
        if(com.group4.ecommerceplatform.services.competitive.CompetitiveRules.special(coupon.getCode()) || coupon.getRestrictedUserId()!=null || coupon.getRestrictedProductId()!=null || coupon.getPriceFloor()!=null)
            throw new IllegalArgumentException("Mã PCG15 dành riêng cho chiến dịch cạnh tranh.");
        String normalizedCode = coupon.getCode().trim().toUpperCase(Locale.ROOT);
        String normalizedType = coupon.getDiscountType().trim().toUpperCase(Locale.ROOT);

        if (coupon.getId() != null) {
            Coupon existing = getCouponById(coupon.getId());
            couponRepository.findByCodeIgnoreCase(normalizedCode)
                    .filter(c -> !c.getId().equals(existing.getId()))
                    .ifPresent(c -> { throw new IllegalArgumentException("Mã giảm giá đã tồn tại"); });

            existing.setCode(normalizedCode);
            existing.setDescription(coupon.getDescription() != null ? coupon.getDescription().trim() : null);
            existing.setDiscountType(normalizedType);
            existing.setDiscountValue(coupon.getDiscountValue());
            existing.setMinOrderAmount(coupon.getMinOrderAmount() != null ? coupon.getMinOrderAmount() : BigDecimal.ZERO);
            existing.setMaxDiscountAmount(coupon.getMaxDiscountAmount());
            existing.setUsageLimit(coupon.getUsageLimit());
            existing.setStartDate(coupon.getStartDate());
            existing.setEndDate(coupon.getEndDate());
            if (coupon.getIsActive() != null) {
                existing.setIsActive(coupon.getIsActive());
            }
            return couponRepository.save(existing);
        }

        if (couponRepository.findByCodeIgnoreCase(normalizedCode).isPresent()) {
            throw new IllegalArgumentException("Mã giảm giá đã tồn tại");
        }

        coupon.setCode(normalizedCode);
        coupon.setDiscountType(normalizedType);
        if (coupon.getDescription() != null) {
            coupon.setDescription(coupon.getDescription().trim());
        }
        if (coupon.getMinOrderAmount() == null) {
            coupon.setMinOrderAmount(BigDecimal.ZERO);
        }
        coupon.setUsedCount(0);
        if (coupon.getIsActive() == null) {
            coupon.setIsActive(true);
        }
        return couponRepository.save(coupon);
    }

    @Override
    @Transactional
    public void toggleCouponStatus(Integer id) {
        Coupon coupon = getCouponById(id);
        coupon.setIsActive(!Boolean.TRUE.equals(coupon.getIsActive()));
        couponRepository.save(coupon);
    }

    private void validateCoupon(Coupon coupon) {
        if (coupon == null) {
            throw new IllegalArgumentException("Thông tin mã giảm giá không được để trống");
        }
        AdminInput.length(coupon.getDescription(), 255, "Mô tả mã giảm giá");
        AdminInput.money(coupon.getDiscountValue(), "Giá trị giảm");
        AdminInput.money(coupon.getMinOrderAmount(), "Giá trị đơn tối thiểu");
        AdminInput.money(coupon.getMaxDiscountAmount(), "Mức giảm tối đa");
        if (coupon.getCode() == null || coupon.getCode().trim().length() < 3 || coupon.getCode().trim().length() > 50) {
            throw new IllegalArgumentException("Mã giảm giá phải có từ 3 đến 50 ký tự");
        }
        if (coupon.getDiscountType() == null
                || (!"PERCENT".equalsIgnoreCase(coupon.getDiscountType().trim())
                && !"FIXED".equalsIgnoreCase(coupon.getDiscountType().trim()))) {
            throw new IllegalArgumentException("Loại giảm giá chỉ hỗ trợ PERCENT hoặc FIXED");
        }
        if (coupon.getDiscountValue() == null || coupon.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá trị giảm phải lớn hơn 0");
        }
        if ("PERCENT".equalsIgnoreCase(coupon.getDiscountType().trim())
                && coupon.getDiscountValue().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Giảm theo phần trăm không được vượt quá 100%");
        }
        if (coupon.getMinOrderAmount() != null && coupon.getMinOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Giá trị đơn tối thiểu không được âm");
        }
        if (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Mức giảm tối đa không được âm");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsageLimit() <= 0) {
            throw new IllegalArgumentException("Giới hạn lượt dùng phải lớn hơn 0");
        }
        if (coupon.getStartDate() == null || coupon.getEndDate() == null) {
            throw new IllegalArgumentException("Ngày bắt đầu và ngày kết thúc không được để trống");
        }
        if (!coupon.getEndDate().isAfter(coupon.getStartDate())) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau ngày bắt đầu");
        }
    }
}
