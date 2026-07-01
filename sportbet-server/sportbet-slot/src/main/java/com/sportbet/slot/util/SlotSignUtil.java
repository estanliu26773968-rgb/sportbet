package com.sportbet.slot.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

public final class SlotSignUtil {

    private SlotSignUtil() {
    }

    public static String buildSignContent(Long sessionId, String spinId, String result,
                                          BigDecimal winAmount, String timestamp) {
        return "result=" + result
                + "&sessionId=" + sessionId
                + "&spinId=" + spinId
                + "&timestamp=" + timestamp
                + "&winAmount=" + winAmount.stripTrailingZeros().toPlainString();
    }

    public static String sign(String apiKey, String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(apiKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("签名计算失败", ex);
        }
    }

    public static boolean verify(String apiKey, String content, String sign) {
        return sign != null && sign.equalsIgnoreCase(sign(apiKey, content));
    }
}
