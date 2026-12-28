package com.group4.ecommerceplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PcBuildSelectionItemDto {
    private String slotType;
    private Integer productId;
    private Integer quantity = 1;
}
