package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import com.sportbet.sportsbook.util.OddsCalcUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 串关派彩计算器：按腿结果折算有效赔率后连乘。
 */
public final class ParlaySettlementCalculator {

    private static final int SCALE = 4;

    private ParlaySettlementCalculator() {
    }

    public static BigDecimal effectiveLegOdds(BigDecimal odds, String legResult) {
        ParlayItemResult result = ParlayItemResult.fromCode(legResult);
        if (result == null || odds == null) {
            return BigDecimal.ONE;
        }
        return switch (result) {
            case WIN -> odds;
            case HALF_WIN -> halfWinEffectiveOdds(odds);
            case VOID -> BigDecimal.ONE;
            case LOSE, HALF_LOSE -> BigDecimal.ZERO;
        };
    }

    /**
     * 亚洲盘赢半：有效赔率 = 1 + (odds - 1) / 2
     */
    public static BigDecimal halfWinEffectiveOdds(BigDecimal odds) {
        BigDecimal unit = BigDecimal.ONE;
        BigDecimal profit = odds.subtract(unit);
        return unit.add(profit.divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP));
    }

    public static BigDecimal calculateTotalSettleOdds(List<ParlayItem> items) {
        List<BigDecimal> effective = items.stream()
                .map(item -> effectiveLegOdds(item.getOddsValue(), item.getResult()))
                .toList();
        return ParlayOddsEngine.calculateTotalOdds(effective);
    }

    public static BigDecimal calculatePayout(BigDecimal stake, List<ParlayItem> items, ParlaySettleStatus orderResult) {
        BigDecimal normalizedStake = stake == null ? BigDecimal.ZERO : stake.setScale(SCALE, RoundingMode.HALF_UP);
        return switch (orderResult) {
            case WIN, HALF_WIN -> OddsCalcUtil.calcPotentialWin(
                    normalizedStake, calculateTotalSettleOdds(items));
            case HALF_LOSE -> normalizedStake.divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP);
            case VOID, CANCEL -> normalizedStake;
            case LOSE -> BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        };
    }
}
