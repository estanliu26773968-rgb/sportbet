package com.sportbet.sportsbook.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class OddsCalcUtil {

    private OddsCalcUtil() {
    }

    public static BigDecimal multiplyOdds(List<BigDecimal> oddsList) {
        BigDecimal total = BigDecimal.ONE;
        for (BigDecimal odds : oddsList) {
            total = total.multiply(odds);
        }
        return total.setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal calcPotentialWin(BigDecimal stake, BigDecimal totalOdds) {
        return stake.multiply(totalOdds).setScale(4, RoundingMode.HALF_UP);
    }

    public static boolean oddsMatches(BigDecimal expected, BigDecimal actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return expected.setScale(4, RoundingMode.HALF_UP)
                .compareTo(actual.setScale(4, RoundingMode.HALF_UP)) == 0;
    }
}
