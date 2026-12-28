package com.group4.ecommerceplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PcBuildItemSummaryDto {
    private String slotType;
    private Integer productId;
    private String productName;
    private String categoryCode;
    private String brandName;
    private String thumbnailUrl;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal lineTotal;
    private Integer stockQuantity;
    private String shortSpecs;
}
