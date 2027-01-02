package com.group4.ecommerceplatform.bank;
import java.math.BigDecimal;
public final class VietQrPayload {
    private VietQrPayload() {}
    // NAPAS QRIBFTTA uses ASCII fields, with two decimal digits for their lengths.
    private static String field(String tag, String value) {
        if (value.length()>99) throw new IllegalArgumentException();
        return tag + (value.length()<10 ? "0" : "") + value.length() + value;
    }

    public static String payload(String code,String account,BigDecimal amount,String memo) {
        String vnd=amount.toBigIntegerExact().toString();
        if (code==null || !code.matches("[0-9]{6}") || account==null || !account.matches("[0-9]{1,19}") || !vnd.matches("[1-9][0-9]{0,12}") || !memo.matches("PCGEAR[1-9][0-9]{0,9}"))
            throw new IllegalArgumentException("Thông tin chuyển khoản không hợp lệ");
        String beneficiary=field("00",code)+field("01",account);
        String merchant=field("00","A000000727")+field("01",beneficiary)+field("02","QRIBFTTA");
        String body="000201010212"+field("38",merchant)+"5303704"+field("54",vnd)
                +"5802VN"+field("62",field("08",memo))+"6304";
        return body + "%04X".formatted(crc(body));
    }

    static int crc(String ascii) {
        int value=0xffff;
        for (int i=0;i<ascii.length();i++) {
            value ^= ascii.charAt(i)<<8;
            for (int bit=0;bit<8;bit++)
                value=((value<<1)^((value&0x8000)==0?0:0x1021))&0xffff;
        }
        return value;
    }

}
