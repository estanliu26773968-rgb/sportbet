package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ThirdPartyGameReportSummaryVO {
    private BigDecimal totalBetAmount;
    private BigDecimal totalValidBet;
    private BigDecimal totalWinLoss;
    private BigDecimal totalRebateAmount;
}
