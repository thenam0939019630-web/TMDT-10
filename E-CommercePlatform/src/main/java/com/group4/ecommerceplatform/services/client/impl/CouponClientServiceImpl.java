package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.dto.CouponApplyResultDto;
import com.group4.ecommerceplatform.entities.Coupon;
import com.group4.ecommerceplatform.repositories.CouponRepository;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class CouponClientServiceImpl implements CouponClientService {

    @Autowired
    private CouponRepository couponRepository;

    @Override
    @Transactional(readOnly = true)
    public CouponApplyResultDto previewCoupon(String couponCode, BigDecimal subtotal) {
        return previewCouponForCart(couponCode,subtotal,null,java.util.List.of());
    }

    @Override @Transactional(readOnly=true)
    public CouponApplyResultDto previewCouponForCart(String couponCode, BigDecimal subtotal,Integer userId,java.util.List<com.group4.ecommerceplatform.services.client.QuoteCodec.Line> lines) {
        BigDecimal safeSubtotal = subtotal != null && subtotal.signum() > 0 ? subtotal : BigDecimal.ZERO;
        String normalized = normalizeCode(couponCode);
        if (normalized.isEmpty()) {
            return CouponApplyResultDto.invalid("", safeSubtotal, "Vui lòng nhập mã giảm giá");
        }
        if (normalized.length() > 50) {
            return CouponApplyResultDto.invalid(normalized, safeSubtotal, "Mã giảm giá không hợp lệ");
        }

        Coupon coupon = couponRepository.findByCodeIgnoreCase(normalized).orElse(null);
        if (coupon == null) {
            return CouponApplyResultDto.invalid(normalized, safeSubtotal, "Mã giảm giá không tồn tại");
        }

        String error = validateEligibility(coupon, safeSubtotal, LocalDateTime.now());
        if (error != null) {
            return CouponApplyResultDto.invalid(coupon.getCode(), safeSubtotal, error);
        }

        try { validateScope(coupon,userId,lines); }
        catch(IllegalArgumentException ex){return CouponApplyResultDto.invalid(coupon.getCode(),safeSubtotal,ex.getMessage());}
        BigDecimal discount = computeDiscount(coupon, safeSubtotal);
        BigDecimal finalPrice = safeSubtotal.subtract(discount).max(BigDecimal.ZERO);

        return new CouponApplyResultDto(
                true,
                coupon.getCode(),
                coupon.getDescription(),
                coupon.getDiscountType(),
                coupon.getDiscountValue(),
                safeSubtotal,
                discount,
                finalPrice,
                "Áp dụng mã " + coupon.getCode() + " thành công (-" + formatVnd(discount) + "đ)"
        );
    }

    @Override
    @Transactional
    public ConsumedCoupon consumeCouponForOrder(String couponCode, BigDecimal subtotal) {
        return consumeCouponForCart(couponCode,subtotal,null,java.util.List.of());
    }

    @Override @Transactional
    public ConsumedCoupon consumeCouponForCart(String couponCode, BigDecimal subtotal,Integer userId,java.util.List<com.group4.ecommerceplatform.services.client.QuoteCodec.Line> lines) {
        BigDecimal safeSubtotal = subtotal != null && subtotal.signum() > 0 ? subtotal : BigDecimal.ZERO;
        String normalized = normalizeCode(couponCode);
        if (normalized.isEmpty() || normalized.length() > 50) {
            throw new IllegalArgumentException("Mã giảm giá không hợp lệ");
        }

        Coupon coupon = couponRepository.findByCodeIgnoreCaseForUpdate(normalized)
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại"));

        String error = validateEligibility(coupon, safeSubtotal, LocalDateTime.now());
        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        validateScope(coupon,userId,lines);
        BigDecimal discount = computeDiscount(coupon, safeSubtotal);
        BigDecimal finalPrice = safeSubtotal.subtract(discount).max(BigDecimal.ZERO);

        int currentUsed = coupon.getUsedCount() != null ? coupon.getUsedCount() : 0;
        coupon.setUsedCount(Math.addExact(currentUsed, 1));
        couponRepository.save(coupon);

        return new ConsumedCoupon(coupon, discount, finalPrice);
    }

    @Override
    @Transactional
    public void releaseCouponUsage(Integer couponId) {
        if (couponId == null || couponId <= 0) {
            return;
        }
        couponRepository.findByIdForUpdate(couponId).ifPresent(coupon -> {
            int currentUsed = coupon.getUsedCount() != null ? coupon.getUsedCount() : 0;
            if (currentUsed > 0) {
                coupon.setUsedCount(currentUsed - 1);
                couponRepository.save(coupon);
            }
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Coupon> getAvailableCoupons() {
        LocalDateTime now = LocalDateTime.now();
        return couponRepository.findByIsActiveTrueOrderByEndDateAsc().stream()
                .filter(c -> c.getRestrictedUserId()==null && c.getRestrictedProductId()==null && c.getPriceFloor()==null)
                .filter(c -> c.getStartDate() != null && c.getEndDate() != null)
                .filter(c -> !now.isBefore(c.getStartDate()) && !now.isAfter(c.getEndDate()))
                .filter(c -> c.getUsageLimit() == null
                        || (c.getUsedCount() != null ? c.getUsedCount() : 0) < c.getUsageLimit())
                .toList();
    }

    private void validateScope(Coupon coupon,Integer userId,java.util.List<com.group4.ecommerceplatform.services.client.QuoteCodec.Line> lines){
        if(coupon.getRestrictedUserId()==null&&coupon.getRestrictedProductId()==null&&coupon.getPriceFloor()==null)return;
        if(coupon.getEndDate()==null||!LocalDateTime.now().isBefore(coupon.getEndDate()))throw new IllegalArgumentException("Mã ưu đãi đã hết hạn.");
        var prices=new java.util.HashMap<Integer,BigDecimal>();
        if(lines!=null)for(var line:lines)if(line.quantity()>0)prices.put(line.productId(),line.unitPrice());
        com.group4.ecommerceplatform.services.competitive.CompetitiveRules.scoped(coupon.getRestrictedUserId(),coupon.getRestrictedProductId(),coupon.getPriceFloor(),coupon.getDiscountValue(),userId,prices);
        if(!"FIXED".equals(coupon.getDiscountType())||coupon.getUsageLimit()==null||coupon.getUsageLimit()!=1)throw new IllegalArgumentException("Mã ưu đãi không hợp lệ.");
    }

    private String validateEligibility(Coupon coupon, BigDecimal subtotal, LocalDateTime now) {
        if (!Boolean.TRUE.equals(coupon.getIsActive())) {
            return "Mã giảm giá hiện không còn hoạt động";
        }
        if (coupon.getStartDate() != null && now.isBefore(coupon.getStartDate())) {
            return "Mã giảm giá chưa đến thời gian áp dụng";
        }
        if (coupon.getEndDate() != null && now.isAfter(coupon.getEndDate())) {
            return "Mã giảm giá đã hết hạn sử dụng";
        }
        int used = coupon.getUsedCount() != null ? coupon.getUsedCount() : 0;
        if (coupon.getUsageLimit() != null && used >= coupon.getUsageLimit()) {
            return "Mã giảm giá đã hết lượt sử dụng";
        }
        BigDecimal minOrder = coupon.getMinOrderAmount() != null ? coupon.getMinOrderAmount() : BigDecimal.ZERO;
        if (subtotal.compareTo(minOrder) < 0) {
            return "Đơn hàng tối thiểu " + formatVnd(minOrder) + "đ để áp dụng mã này";
        }
        if (!java.util.Set.of("PERCENT", "FIXED").contains(
                coupon.getDiscountType() == null ? "" : coupon.getDiscountType().toUpperCase(Locale.ROOT))
                || (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount().signum() < 0)) {
            return "Cấu hình mã giảm giá không hợp lệ";
        }
        if (coupon.getDiscountValue() == null || coupon.getDiscountValue().signum() <= 0) {
            return "Cấu hình mã giảm giá không hợp lệ";
        }
        return null;
    }

    private BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount;
        if ("PERCENT".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
        } else if ("FIXED".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = coupon.getDiscountValue().setScale(0, RoundingMode.HALF_UP);
        } else {
            throw new IllegalArgumentException("Loại mã giảm giá không hợp lệ");
        }

        if (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount().signum() >= 0
                && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
            discount = coupon.getMaxDiscountAmount().setScale(0, RoundingMode.HALF_UP);
        }
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        if (discount.signum() < 0) {
            discount = BigDecimal.ZERO;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private String formatVnd(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);
        return nf.format(amount != null ? amount : BigDecimal.ZERO);
    }
}
