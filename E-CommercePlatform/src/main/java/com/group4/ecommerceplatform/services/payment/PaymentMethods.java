package com.group4.ecommerceplatform.services.payment;
import java.util.Locale;
import java.util.Set;
/** Only COD and VietQR are accepted for new orders. */
public final class PaymentMethods {
    private PaymentMethods() {}
    public static final Set<String> METHODS = Set.of("COD", "BANK_TRANSFER");
    public static String normalize(String method) {
        String m=method==null?"":method.trim().toUpperCase(Locale.ROOT);
        if("CASH".equals(m)) m="COD";
        if(!METHODS.contains(m)) throw new IllegalArgumentException("Chỉ hỗ trợ COD và chuyển khoản VietQR");
        return m;
    }
}
