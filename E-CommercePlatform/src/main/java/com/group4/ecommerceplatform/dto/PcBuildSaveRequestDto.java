package com.group4.ecommerceplatform.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PcBuildSaveRequestDto {
    private Integer buildId;
    private String name;
    private String purpose;
    private List<PcBuildSelectionItemDto> items = new ArrayList<>();
}
