package com.sportbet.casino.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

public final class CasinoSignUtil {

    private CasinoSignUtil() {
    }

    public static String buildSignContent(Long tableId, String sessionNo, String result, String timestamp) {
        return "result=" + result
                + "&sessionNo=" + sessionNo
                + "&tableId=" + tableId
                + "&timestamp=" + timestamp;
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
