package com.group4.ecommerceplatform.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ContactFormDto {
    private String fullName;
    private String email;
    private String phone;
    private String subject;
    private String message;
}
