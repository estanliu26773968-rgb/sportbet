package com.sportbet.casino.blackjack.engine;

import com.sportbet.casino.blackjack.domain.enums.BjHandOutcome;
import com.sportbet.casino.blackjack.domain.enums.BjSettleStatus;
import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.casino.blackjack.engine.model.SettlementResult;
import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class BlackjackSettlementEngine {

    private final BlackjackProperties properties;

    public BlackjackSettlementEngine(BlackjackProperties properties) {
        this.properties = properties;
    }

    public SettlementResult settle(BigDecimal betAmount, HandState playerHand, BjHandOutcome outcome) {
        BigDecimal effectiveBet = effectiveBet(betAmount, playerHand);
        BigDecimal multiplier = resolveMultiplier(outcome);
        BigDecimal payout = effectiveBet.multiply(multiplier).setScale(4, RoundingMode.HALF_UP);
        BjSettleStatus settleStatus = resolveSettleStatus(outcome);

        return SettlementResult.builder()
                .handOutcome(outcome)
                .settleStatus(settleStatus)
                .totalMultiplier(multiplier)
                .payoutAmount(payout)
                .effectiveBet(effectiveBet)
                .build();
    }

    private BigDecimal effectiveBet(BigDecimal betAmount, HandState playerHand) {
        BigDecimal base = playerHand.isDoubled()
                ? betAmount.multiply(new BigDecimal("2"))
                : betAmount;
        return base.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveMultiplier(BjHandOutcome outcome) {
        return switch (outcome) {
            case BLACKJACK -> BigDecimal.ONE.add(properties.getBlackjackPayoutRatio());
            case WIN -> new BigDecimal("2");
            case PUSH -> BigDecimal.ONE;
            case LOSE -> BigDecimal.ZERO;
        };
    }

    private BjSettleStatus resolveSettleStatus(BjHandOutcome outcome) {
        return switch (outcome) {
            case BLACKJACK, WIN -> BjSettleStatus.WIN;
            case PUSH -> BjSettleStatus.PUSH;
            case LOSE -> BjSettleStatus.LOSE;
        };
    }
}
