package com.group4.ecommerceplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CompatibilityIssueDto {
    private String severity; // ERROR or WARNING
    private String code;
    private String message;
    private List<String> slots;
}
