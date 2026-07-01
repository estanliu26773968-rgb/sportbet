package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinanceDashboardVO {
    private BigDecimal todayRecharge;
    private BigDecimal todayWithdraw;
    private BigDecimal todayGgr;
    private BigDecimal monthRecharge;
    private BigDecimal monthWithdraw;
    private BigDecimal monthProfit;
    private Integer pendingRechargeAudit;
    private Integer pendingWithdrawAudit;
    private Integer pendingManualAdjust;
    private Integer activeRiskAlerts;
    private BigDecimal largeRechargeThreshold;
    private BigDecimal largeWithdrawThreshold;
}
