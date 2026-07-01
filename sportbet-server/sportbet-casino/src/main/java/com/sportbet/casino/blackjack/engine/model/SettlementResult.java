package com.sportbet.casino.blackjack.engine.model;

import com.sportbet.casino.blackjack.domain.enums.BjHandOutcome;
import com.sportbet.casino.blackjack.domain.enums.BjSettleStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SettlementResult {

    private BjHandOutcome handOutcome;
    private BjSettleStatus settleStatus;
    private BigDecimal totalMultiplier;
    private BigDecimal payoutAmount;
    private BigDecimal effectiveBet;
}
