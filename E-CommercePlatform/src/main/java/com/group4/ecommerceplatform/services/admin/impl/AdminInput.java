package com.group4.ecommerceplatform.services.admin.impl;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;

/** Shared validation for values persisted by the admin forms. */
final class AdminInput {
    private AdminInput() { }

    static void length(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException(label + " không được vượt quá " + max + " ký tự");
        }
    }

    static void money(BigDecimal value, String label) {
        if (value != null && (value.stripTrailingZeros().scale() > 2
                || value.abs().compareTo(new BigDecimal("9999999999999999.99")) > 0)) {
            throw new IllegalArgumentException(label + " phải nằm trong giới hạn DECIMAL(18,2)");
        }
    }

    static String imageUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String url = value.trim();
        length(url, 500, "URL ảnh");
        try {
            URI uri = new URI(url);
            boolean web = ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getRawUserInfo() == null;
            boolean local = uri.getScheme() == null && uri.getRawAuthority() == null
                    && url.startsWith("/") && !url.startsWith("//");
            if ((web || local) && url.indexOf('\\') < 0 && url.chars().noneMatch(Character::isISOControl)) return url;
        } catch (URISyntaxException ignored) {
            // Report the same validation message for malformed and disallowed URLs.
        }
        throw new IllegalArgumentException("URL ảnh phải dùng HTTP(S) hoặc đường dẫn bắt đầu bằng / trong website");
    }
}
