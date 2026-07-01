package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.sportsbook.util.OddsCalcUtil;

import java.math.BigDecimal;
import java.util.List;

public final class ParlayOddsEngine {

    private ParlayOddsEngine() {
    }

    public static BigDecimal calculateTotalOdds(List<BigDecimal> legOdds) {
        if (legOdds == null || legOdds.isEmpty()) {
            return BigDecimal.ONE;
        }
        return OddsCalcUtil.multiplyOdds(legOdds);
    }

    public static BigDecimal calculatePotentialWin(BigDecimal stake, List<BigDecimal> legOdds) {
        return OddsCalcUtil.calcPotentialWin(stake, calculateTotalOdds(legOdds));
    }
}
