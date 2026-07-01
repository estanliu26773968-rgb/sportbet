package com.sportbet.casino.roulette.engine;

import com.sportbet.casino.roulette.domain.enums.RlBetType;
import com.sportbet.casino.roulette.domain.enums.RlSettleStatus;
import com.sportbet.casino.roulette.engine.model.RlBetLine;
import com.sportbet.casino.roulette.engine.model.RlLineResult;
import com.sportbet.casino.roulette.engine.model.RlPayoutResult;
import com.sportbet.casino.roulette.engine.model.SpinOutcome;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class RoulettePayoutEngine {

    public RlPayoutResult calculate(List<RlBetLine> bets, SpinOutcome outcome) {
        List<RlLineResult> lineResults = new ArrayList<>();
        BigDecimal totalBet = BigDecimal.ZERO;
        BigDecimal totalPayout = BigDecimal.ZERO;

        for (RlBetLine bet : bets) {
            boolean hit = isHit(bet, outcome);
            BigDecimal multiplier = hit ? totalReturnMultiplier(bet.getBetType()) : BigDecimal.ZERO;
            BigDecimal payout = bet.getAmount().multiply(multiplier).setScale(4, RoundingMode.HALF_UP);
            totalBet = totalBet.add(bet.getAmount());
            totalPayout = totalPayout.add(payout);
            lineResults.add(RlLineResult.builder()
                    .betType(bet.getBetType())
                    .betNumber(bet.getBetNumber())
                    .betAmount(bet.getAmount())
                    .hit(hit)
                    .multiplier(multiplier)
                    .payoutAmount(payout)
                    .build());
        }

        RlSettleStatus settleStatus = totalPayout.compareTo(BigDecimal.ZERO) > 0
                ? RlSettleStatus.WIN : RlSettleStatus.LOSE;

        return RlPayoutResult.builder()
                .spinOutcome(outcome)
                .totalBet(totalBet.setScale(4, RoundingMode.HALF_UP))
                .totalPayout(totalPayout.setScale(4, RoundingMode.HALF_UP))
                .settleStatus(settleStatus)
                .lineResults(lineResults)
                .build();
    }

    boolean isHit(RlBetLine bet, SpinOutcome outcome) {
        return switch (bet.getBetType()) {
            case RED -> "RED".equals(outcome.getColor());
            case BLACK -> "BLACK".equals(outcome.getColor());
            case ODD -> "ODD".equals(outcome.getParity());
            case EVEN -> "EVEN".equals(outcome.getParity());
            case STRAIGHT -> bet.getBetNumber() != null && bet.getBetNumber() == outcome.getNumber();
            case DOZEN_1 -> "DOZEN_1".equals(outcome.getDozen());
            case DOZEN_2 -> "DOZEN_2".equals(outcome.getDozen());
            case DOZEN_3 -> "DOZEN_3".equals(outcome.getDozen());
        };
    }

    BigDecimal totalReturnMultiplier(RlBetType betType) {
        return switch (betType) {
            case STRAIGHT -> new BigDecimal("36");
            case RED, BLACK, ODD, EVEN -> new BigDecimal("2");
            case DOZEN_1, DOZEN_2, DOZEN_3 -> new BigDecimal("3");
        };
    }
}
