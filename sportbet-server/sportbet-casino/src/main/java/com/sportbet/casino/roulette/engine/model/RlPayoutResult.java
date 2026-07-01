package com.sportbet.casino.roulette.engine.model;

import com.sportbet.casino.roulette.domain.enums.RlSettleStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class RlPayoutResult {

    private SpinOutcome spinOutcome;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private RlSettleStatus settleStatus;
    private List<RlLineResult> lineResults;
}
