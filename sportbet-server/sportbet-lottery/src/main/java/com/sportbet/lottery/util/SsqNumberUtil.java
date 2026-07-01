package com.sportbet.lottery.util;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;

import java.util.HashSet;
import java.util.Set;

public final class SsqNumberUtil {

    private SsqNumberUtil() {
    }

    public static void validateBetNumbers(String betNumbers) {
        if (betNumbers == null || !betNumbers.contains("|")) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "双色球号码格式错误");
        }
        String[] parts = betNumbers.split("\\|");
        if (parts.length != 2) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "双色球号码格式错误");
        }
        String[] reds = parts[0].split(",");
        if (reds.length != 6) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "红球必须为6个");
        }
        Set<Integer> redSet = new HashSet<>();
        for (String red : reds) {
            int num = parseBall(red.trim(), 1, 33, "红球");
            if (!redSet.add(num)) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "红球不能重复");
            }
        }
        parseBall(parts[1].trim(), 1, 16, "蓝球");
    }

    public static int[] parseDrawResult(String result) {
        validateBetNumbers(result);
        String[] parts = result.split("\\|");
        int[] draw = new int[7];
        String[] reds = parts[0].split(",");
        for (int i = 0; i < 6; i++) {
            draw[i] = parseBall(reds[i].trim(), 1, 33, "红球");
        }
        draw[6] = parseBall(parts[1].trim(), 1, 16, "蓝球");
        return draw;
    }

    private static int parseBall(String value, int min, int max, String label) {
        try {
            int num = Integer.parseInt(value);
            if (num < min || num > max) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "号码超出范围");
            }
            return num;
        } catch (NumberFormatException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, label + "号码格式错误");
        }
    }
}
