package com.group4.ecommerceplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class CouponApplyResultDto {
    private boolean valid;
    private String code;
    private String description;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;
    private String message;
    private String quoteToken;
    public CouponApplyResultDto(boolean valid,String code,String description,String discountType,BigDecimal discountValue,
        BigDecimal subtotal,BigDecimal discountAmount,BigDecimal finalPrice,String message){
        this.valid=valid;this.code=code;this.description=description;this.discountType=discountType;this.discountValue=discountValue;
        this.subtotal=subtotal;this.discountAmount=discountAmount;this.finalPrice=finalPrice;this.message=message;
    }

    public static CouponApplyResultDto invalid(String code, BigDecimal subtotal, String message) {
        BigDecimal safeSubtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
        return new CouponApplyResultDto(
                false,
                code,
                null,
                null,
                BigDecimal.ZERO,
                safeSubtotal,
                BigDecimal.ZERO,
                safeSubtotal,
                message
        );
    }
}
