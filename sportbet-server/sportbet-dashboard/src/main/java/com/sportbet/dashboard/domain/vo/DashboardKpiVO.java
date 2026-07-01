package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardKpiVO {
    private Integer onlineUsers;
    private Integer newUsers;
    private Integer loginUsers;
    private Integer activeUsers;
    private Integer firstRechargeUsers;
    private BigDecimal rechargeAmount;
    private BigDecimal withdrawAmount;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal ggrAmount;
    private BigDecimal netProfit;
}
