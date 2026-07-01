package com.sportbet.lottery.util;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

public final class SsqPrizeUtil {

    private SsqPrizeUtil() {
    }

    @Data
    @Builder
    public static class PrizeResult {
        private int prizeLevel;
        private BigDecimal prizeAmount;
        private boolean win;
    }

    public static PrizeResult match(String betNumbers, String drawNumbers, int multiple) {
        int[] bet = SsqNumberUtil.parseDrawResult(betNumbers);
        int[] draw = SsqNumberUtil.parseDrawResult(drawNumbers);

        Set<Integer> betReds = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            betReds.add(bet[i]);
        }
        Set<Integer> drawReds = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            drawReds.add(draw[i]);
        }
        int redMatch = 0;
        for (Integer red : betReds) {
            if (drawReds.contains(red)) {
                redMatch++;
            }
        }
        boolean blueMatch = bet[6] == draw[6];

        int level = resolveLevel(redMatch, blueMatch);
        if (level == 0) {
            return PrizeResult.builder().prizeLevel(0).prizeAmount(BigDecimal.ZERO).win(false).build();
        }
        BigDecimal base = basePrize(level);
        BigDecimal total = base.multiply(BigDecimal.valueOf(Math.max(1, multiple)));
        return PrizeResult.builder().prizeLevel(level).prizeAmount(total).win(true).build();
    }

    private static int resolveLevel(int redMatch, boolean blueMatch) {
        if (redMatch == 6 && blueMatch) {
            return 1;
        }
        if (redMatch == 6) {
            return 2;
        }
        if (redMatch == 5 && blueMatch) {
            return 3;
        }
        if (redMatch == 5 || (redMatch == 4 && blueMatch)) {
            return 4;
        }
        if (redMatch == 4 || (redMatch == 3 && blueMatch)) {
            return 5;
        }
        if (blueMatch && redMatch <= 2) {
            return 6;
        }
        return 0;
    }

    private static BigDecimal basePrize(int level) {
        return switch (level) {
            case 1 -> new BigDecimal("5000000.0000");
            case 2 -> new BigDecimal("100000.0000");
            case 3 -> new BigDecimal("3000.0000");
            case 4 -> new BigDecimal("200.0000");
            case 5 -> new BigDecimal("10.0000");
            case 6 -> new BigDecimal("5.0000");
            default -> BigDecimal.ZERO;
        };
    }
}
