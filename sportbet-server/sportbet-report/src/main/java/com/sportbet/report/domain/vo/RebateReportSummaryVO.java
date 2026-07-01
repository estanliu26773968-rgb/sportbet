package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RebateReportSummaryVO {
    private BigDecimal totalBetAmount;
    private BigDecimal totalValidBet;
    private BigDecimal totalRebateAmount;
    private BigDecimal totalPaidRebate;
    private BigDecimal totalPendingRebate;
}
