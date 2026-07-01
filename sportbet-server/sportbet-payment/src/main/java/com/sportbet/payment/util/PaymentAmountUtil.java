package com.sportbet.payment.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PaymentAmountUtil {

    private PaymentAmountUtil() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return amount.setScale(4, RoundingMode.HALF_UP);
    }

    public static boolean equals(BigDecimal a, BigDecimal b) {
        return normalize(a).compareTo(normalize(b)) == 0;
    }

    public static BigDecimal calcFee(BigDecimal amount, BigDecimal feeRate) {
        if (feeRate == null || feeRate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return amount.multiply(feeRate).setScale(4, RoundingMode.HALF_UP);
    }
}
