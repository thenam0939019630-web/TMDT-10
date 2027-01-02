package com.group4.ecommerceplatform.bank;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public record BankConfig(@Value("${bank.code:}") String code,
                         @Value("${bank.account-number:}") String account,
                         @Value("${bank.account-name:}") String holder,
                         @Value("${bank.name:}") String name) {
    public boolean available() {
        return code.matches("[0-9]{6}") && account.matches("[0-9]{1,19}")
                && !holder.isBlank() && !name.isBlank();
    }

    @Override public String toString() { return "BankConfig[configured=" + available() + "]"; }
}
