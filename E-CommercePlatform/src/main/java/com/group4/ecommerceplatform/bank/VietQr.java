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

    public static String payload(BankConfig bank, BigDecimal amount, String memo) {
        if (!bank.available()) throw new IllegalArgumentException("Thông tin chuyển khoản không hợp lệ");
        return VietQrPayload.payload(bank.code(),bank.account(),amount,memo);
    }
    static int crc(String ascii) { return VietQrPayload.crc(ascii); }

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
