package com.sportbet.casino.util;

import com.sportbet.casino.domain.dto.BetAreaDTO;
import com.sportbet.casino.domain.enums.BetArea;
import com.sportbet.casino.domain.enums.CasinoSettleResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class BaccaratSettlementUtil {

    private BaccaratSettlementUtil() {
    }

    public static BigDecimal calcAreaPayout(String betArea, BigDecimal stake, String gameResult) {
        if (gameResult.equalsIgnoreCase(betArea)) {
            return switch (BetArea.fromCode(betArea)) {
                case BANKER -> stake.multiply(new BigDecimal("1.95")).setScale(4, RoundingMode.HALF_UP);
                case PLAYER -> stake.multiply(new BigDecimal("2.00")).setScale(4, RoundingMode.HALF_UP);
                case TIE -> stake.multiply(new BigDecimal("9.00")).setScale(4, RoundingMode.HALF_UP);
            };
        }
        if ("TIE".equalsIgnoreCase(gameResult)
                && (BetArea.BANKER.getCode().equalsIgnoreCase(betArea)
                || BetArea.PLAYER.getCode().equalsIgnoreCase(betArea))) {
            return stake.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
    }

    public static SettlementSummary settleOrder(List<BetAreaDTO> betAreas, String gameResult) {
        BigDecimal totalStake = BigDecimal.ZERO;
        BigDecimal totalPayout = BigDecimal.ZERO;
        for (BetAreaDTO area : betAreas) {
            totalStake = totalStake.add(area.getAmount());
            totalPayout = totalPayout.add(calcAreaPayout(area.getArea(), area.getAmount(), gameResult));
        }
        totalStake = totalStake.setScale(4, RoundingMode.HALF_UP);
        totalPayout = totalPayout.setScale(4, RoundingMode.HALF_UP);

        CasinoSettleResult resultType;
        if (totalPayout.compareTo(BigDecimal.ZERO) == 0) {
            resultType = CasinoSettleResult.LOSE;
        } else if (totalPayout.compareTo(totalStake) == 0) {
            resultType = CasinoSettleResult.PUSH;
        } else {
            resultType = CasinoSettleResult.WIN;
        }
        BigDecimal netAmount = totalPayout.subtract(totalStake).setScale(4, RoundingMode.HALF_UP);
        return new SettlementSummary(totalStake, totalPayout, netAmount, resultType);
    }

    public record SettlementSummary(BigDecimal totalStake, BigDecimal totalPayout,
                                   BigDecimal netAmount, CasinoSettleResult resultType) {
    }
}
