package com.sportbet.casino.dragontiger.engine.model;

import com.sportbet.casino.dragontiger.domain.enums.DtSettleStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class DtPayoutResult {

    private DealOutcome dealOutcome;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private DtSettleStatus settleStatus;
    private List<DtLineResult> lineResults;
}
