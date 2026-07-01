package com.sportbet.crypto.util;

import com.sportbet.common.util.AmountSignFormatter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CryptoSignUtil {

    private CryptoSignUtil() {
    }

    public static String buildSignContent(String address, String txHash, String chain,
                                          BigDecimal amount, Integer confirmations,
                                          String status, String timestamp) {
        return buildSignContent(address, txHash, chain,
                AmountSignFormatter.canonical(amount), confirmations, status, timestamp);
    }

    public static String buildSignContent(String address, String txHash, String chain,
                                          String amount, Integer confirmations,
                                          String status, String timestamp) {
        return "address=" + address
                + "&amount=" + amount
                + "&chain=" + chain
                + "&confirmations=" + confirmations
                + "&status=" + status
                + "&timestamp=" + timestamp
                + "&txHash=" + txHash;
    }

    public static boolean verifyCallbackSign(String apiKey, String address, String txHash, String chain,
                                             BigDecimal amount, Integer confirmations, String status,
                                             String timestamp, String sign) {
        if (sign == null) {
            return false;
        }
        List<String> variants = AmountSignFormatter.signVariants(amount);
        for (String amountPart : variants) {
            String content = buildSignContent(address, txHash, chain, amountPart, confirmations, status, timestamp);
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
