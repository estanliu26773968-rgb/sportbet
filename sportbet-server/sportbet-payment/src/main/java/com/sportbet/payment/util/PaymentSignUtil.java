package com.sportbet.payment.util;

import com.sportbet.common.util.AmountSignFormatter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class PaymentSignUtil {

    private PaymentSignUtil() {
    }

    public static String buildSignContent(String merchantNo, String orderNo, String thirdOrderNo,
                                          BigDecimal amount, String status, String timestamp) {
        return buildSignContent(merchantNo, orderNo, thirdOrderNo,
                AmountSignFormatter.canonical(amount), status, timestamp);
    }

    public static String buildSignContent(String merchantNo, String orderNo, String thirdOrderNo,
                                          String amount, String status, String timestamp) {
        return "amount=" + amount
                + "&merchantNo=" + merchantNo
                + "&orderNo=" + orderNo
                + "&status=" + status
                + "&thirdOrderNo=" + thirdOrderNo
                + "&timestamp=" + timestamp;
    }

    public static boolean verifyCallbackSign(String apiKey, String merchantNo, String orderNo,
                                             String thirdOrderNo, BigDecimal amount, String status,
                                             String timestamp, String sign) {
        if (sign == null) {
            return false;
        }
        List<String> variants = AmountSignFormatter.signVariants(amount);
        for (String amountPart : variants) {
            String content = buildSignContent(merchantNo, orderNo, thirdOrderNo, amountPart, status, timestamp);
            if (verify(apiKey, content, sign)) {
                return true;
            }
        }
        return false;
    }

    public static String sign(String apiKey, String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(apiKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("签名计算失败", ex);
        }
    }

    public static boolean verify(String apiKey, String content, String sign) {
        if (sign == null) {
            return false;
        }
        return sign.equalsIgnoreCase(sign(apiKey, content));
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
