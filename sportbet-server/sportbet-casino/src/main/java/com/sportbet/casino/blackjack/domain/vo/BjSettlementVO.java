package com.sportbet.casino.blackjack.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BjSettlementVO {

    private String orderNo;
    private String settleStatus;
    private String handOutcome;
    private BigDecimal betAmount;
    private BigDecimal effectiveBet;
    private BigDecimal payoutAmount;
    private BigDecimal totalMultiplier;
}
