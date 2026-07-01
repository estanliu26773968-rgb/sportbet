package com.sportbet.common.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 第三方回调 HMAC 签名字段中的金额规范化（兼容 100 / 100.0 / 100.0000）。
 */
public final class AmountSignFormatter {

    private AmountSignFormatter() {
    }

    public static String canonical(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        return amount.stripTrailingZeros().toPlainString();
    }

    public static List<String> signVariants(BigDecimal amount) {
        Set<String> variants = new LinkedHashSet<>();
        if (amount == null) {
            variants.add("0");
            return new ArrayList<>(variants);
        }
        String canonical = canonical(amount);
        variants.add(canonical);
        variants.add(amount.toPlainString());
        if (!canonical.contains(".")) {
            variants.add(canonical + ".0");
        }
        return new ArrayList<>(variants);
    }
}
