package com.group4.ecommerceplatform.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CompatibilityResultDto {
    private boolean compatible = true;
    private BigDecimal totalPrice = BigDecimal.ZERO;
    private int estimatedWattage = 0;
    private int recommendedPsuWattage = 0;
    private List<CompatibilityIssueDto> errors = new ArrayList<>();
    private List<CompatibilityIssueDto> warnings = new ArrayList<>();
    private List<PcBuildItemSummaryDto> items = new ArrayList<>();
}
