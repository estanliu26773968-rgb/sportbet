package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;

import java.util.List;

/**
 * 串关整单结果聚合：任一腿 LOSE/HALF_LOSE 则整单 LOSE；任一腿 VOID 则整单 VOID。
 */
public final class ParlaySettlementAggregator {

    private ParlaySettlementAggregator() {
    }

    public static ParlaySettleStatus aggregate(List<String> legResults) {
        if (legResults == null || legResults.isEmpty()) {
            throw new IllegalArgumentException("串关腿结果不能为空");
        }
        for (String result : legResults) {
            if (result == null || result.isBlank()) {
                throw new IllegalStateException("串关腿结果尚未全部就绪");
            }
        }

        if (legResults.stream().anyMatch(ParlaySettlementAggregator::isLoseLeg)) {
            return ParlaySettleStatus.LOSE;
        }
        if (legResults.stream().anyMatch(ParlaySettlementAggregator::isVoidLeg)) {
            return ParlaySettleStatus.VOID;
        }
        if (legResults.stream().allMatch(ParlaySettlementAggregator::isWinLeg)) {
            return ParlaySettleStatus.WIN;
        }
        if (legResults.stream().allMatch(r -> isWinLeg(r) || isHalfWinLeg(r))) {
            boolean hasHalfWin = legResults.stream().anyMatch(ParlaySettlementAggregator::isHalfWinLeg);
            return hasHalfWin ? ParlaySettleStatus.HALF_WIN : ParlaySettleStatus.WIN;
        }
        return ParlaySettleStatus.LOSE;
    }

    private static boolean isLoseLeg(String result) {
        return ParlayItemResult.LOSE.getCode().equalsIgnoreCase(result)
                || ParlayItemResult.HALF_LOSE.getCode().equalsIgnoreCase(result);
    }

    private static boolean isVoidLeg(String result) {
        return ParlayItemResult.VOID.getCode().equalsIgnoreCase(result);
    }

    private static boolean isWinLeg(String result) {
        return ParlayItemResult.WIN.getCode().equalsIgnoreCase(result);
    }

    private static boolean isHalfWinLeg(String result) {
        return ParlayItemResult.HALF_WIN.getCode().equalsIgnoreCase(result);
    }
}
