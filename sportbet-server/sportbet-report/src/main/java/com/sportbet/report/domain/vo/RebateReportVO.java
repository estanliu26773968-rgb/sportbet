package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class RebateReportVO {
    private String productType;
    private String productTypeLabel;
    private LocalDate statDate;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal rebateRate;
    private BigDecimal rebateAmount;
    private BigDecimal paidRebate;
    private BigDecimal pendingRebate;
}
