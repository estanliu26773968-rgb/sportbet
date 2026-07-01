package com.sportbet.casino.baccarat.engine;

import com.sportbet.casino.baccarat.dto.BaccaratBetAreaDTO;
import com.sportbet.casino.baccarat.enums.BaccaratBetArea;
import com.sportbet.casino.baccarat.enums.BaccaratSettleResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class BaccaratSettlementEngine {

    private BaccaratSettlementEngine() {
    }

    public static BigDecimal calcAreaPayout(String betArea, BigDecimal stake, BaccaratRulesEngine.DealResult deal) {
        BaccaratBetArea area = BaccaratBetArea.fromCode(betArea);
        BigDecimal scaledStake = stake.setScale(4, RoundingMode.HALF_UP);
        String result = deal.getResult();

        BigDecimal payout = switch (area) {
            case BANKER -> result.equals(BaccaratBetArea.BANKER.getCode())
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : tiePush(result, betArea, scaledStake);
            case PLAYER -> result.equals(BaccaratBetArea.PLAYER.getCode())
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : tiePush(result, betArea, scaledStake);
            case TIE -> result.equals(BaccaratBetArea.TIE.getCode())
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case BANKER_PAIR -> deal.isBankerPair()
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case PLAYER_PAIR -> deal.isPlayerPair()
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case ANY_PAIR -> (deal.isBankerPair() || deal.isPlayerPair())
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case PERFECT_PAIR -> deal.isPerfectPair()
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case LUCKY_6 -> {
                BigDecimal multiplier = BaccaratOddsTable.luckySixMultiplier(deal);
                yield multiplier.compareTo(BigDecimal.ZERO) > 0
                        ? scaledStake.multiply(multiplier).setScale(4, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            }
            case SUPER_6 -> deal.isSuperSix()
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case PANDA_8 -> deal.isPandaEight()
                    ? scaledStake.multiply(BaccaratOddsTable.getOdds(area)).setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            case DRAGON_BONUS -> {
                BigDecimal multiplier = BaccaratOddsTable.dragonBonusMultiplier(deal);
                yield multiplier.compareTo(BigDecimal.ZERO) > 0
                        ? scaledStake.multiply(multiplier).setScale(4, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            }
        };
        return payout;
    }

    private static BigDecimal tiePush(String result, String betArea, BigDecimal stake) {
        if (BaccaratBetArea.TIE.getCode().equals(result)
                && (BaccaratBetArea.BANKER.getCode().equalsIgnoreCase(betArea)
                || BaccaratBetArea.PLAYER.getCode().equalsIgnoreCase(betArea))) {
            return stake;
        }
        return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
    }

    public static SettlementSummary settleOrder(List<BaccaratBetAreaDTO> betAreas, BaccaratRulesEngine.DealResult deal) {
        BigDecimal totalStake = BigDecimal.ZERO;
        BigDecimal totalPayout = BigDecimal.ZERO;
        List<AreaSettleDetail> areaDetails = new ArrayList<>();
        for (BaccaratBetAreaDTO area : betAreas) {
            BigDecimal payout = calcAreaPayout(area.getArea(), area.getAmount(), deal);
            totalStake = totalStake.add(area.getAmount());
            totalPayout = totalPayout.add(payout);
            areaDetails.add(new AreaSettleDetail(
                    area.getArea(),
                    area.getAmount().setScale(4, RoundingMode.HALF_UP),
                    payout,
                    payout.compareTo(BigDecimal.ZERO) > 0
            ));
        }
        totalStake = totalStake.setScale(4, RoundingMode.HALF_UP);
        totalPayout = totalPayout.setScale(4, RoundingMode.HALF_UP);

        BaccaratSettleResult resultType;
        if (totalPayout.compareTo(BigDecimal.ZERO) == 0) {
            resultType = BaccaratSettleResult.LOSE;
        } else if (totalPayout.compareTo(totalStake) == 0) {
            resultType = BaccaratSettleResult.PUSH;
        } else {
            resultType = BaccaratSettleResult.WIN;
        }
        BigDecimal netAmount = totalPayout.subtract(totalStake).setScale(4, RoundingMode.HALF_UP);
        return new SettlementSummary(totalStake, totalPayout, netAmount, resultType, areaDetails);
    }

    public record AreaSettleDetail(String area, BigDecimal stake, BigDecimal payout, boolean hit) {
    }

    public record SettlementSummary(BigDecimal totalStake, BigDecimal totalPayout,
                                    BigDecimal netAmount, BaccaratSettleResult resultType,
                                    List<AreaSettleDetail> areaDetails) {
    }
}
