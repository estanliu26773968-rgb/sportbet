package com.sportbet.crypto.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CryptoAmountUtil {

    private CryptoAmountUtil() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return amount.setScale(4, RoundingMode.HALF_UP);
    }
}
