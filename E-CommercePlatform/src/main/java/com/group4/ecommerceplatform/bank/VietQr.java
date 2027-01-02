package com.group4.ecommerceplatform.bank;

import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.awt.image.BufferedImage;
import java.io.*;
import java.math.BigDecimal;
import java.util.Map;
import javax.imageio.ImageIO;

public final class VietQr {
    private VietQr() {}

    // NAPAS QRIBFTTA uses ASCII fields, with two decimal digits for their lengths.
    private static String field(String tag, String value) {
        if (value.length()>99) throw new IllegalArgumentException();
        return tag + (value.length()<10 ? "0" : "") + value.length() + value;
    }

    public static String payload(BankConfig bank, BigDecimal amount, String memo) {
        String vnd=amount.toBigIntegerExact().toString();
        if (!bank.available() || !vnd.matches("[1-9][0-9]{0,12}") || !memo.matches("PCGEAR[1-9][0-9]{0,9}"))
            throw new IllegalArgumentException("Thông tin chuyển khoản không hợp lệ");
        String beneficiary=field("00",bank.code())+field("01",bank.account());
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

    public static byte[] png(String payload) throws WriterException, IOException {
        var matrix=new QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,512,512,
                Map.of(EncodeHintType.ERROR_CORRECTION,ErrorCorrectionLevel.M,EncodeHintType.MARGIN,4));
        BufferedImage image=new BufferedImage(512,512,BufferedImage.TYPE_BYTE_BINARY);
        for (int y=0;y<512;y++) for (int x=0;x<512;x++)
            image.setRGB(x,y,matrix.get(x,y)?0x000000:0xffffff);
        var bytes=new ByteArrayOutputStream();
        ImageIO.write(image,"png",bytes);
        return bytes.toByteArray();
    }
}
