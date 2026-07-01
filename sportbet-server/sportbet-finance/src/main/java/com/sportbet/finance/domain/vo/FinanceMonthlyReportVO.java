package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinanceMonthlyReportVO {
    private String reportMonth;
    private BigDecimal totalRecharge;
    private BigDecimal totalWithdraw;
    private BigDecimal totalTurnover;
    private BigDecimal platformGgr;
    private BigDecimal platformNetProfit;
    private BigDecimal agentCommission;
    private BigDecimal vipReward;
    private BigDecimal activityReward;
}
