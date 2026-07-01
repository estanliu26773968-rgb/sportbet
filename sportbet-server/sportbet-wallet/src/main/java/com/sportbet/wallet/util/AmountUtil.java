package com.sportbet.wallet.util;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class AmountUtil {

    private static final int SCALE = 4;

    private AmountUtil() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "金额不能为空");
        }
        BigDecimal normalized = amount.setScale(SCALE, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "金额必须大于0");
        }
        return normalized;
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return a.add(b).setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return a.subtract(b).setScale(SCALE, RoundingMode.HALF_UP);
    }
}
