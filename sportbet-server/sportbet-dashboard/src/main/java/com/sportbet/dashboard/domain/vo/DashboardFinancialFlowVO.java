package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardFinancialFlowVO {
    private BigDecimal rechargeInflow;
    private BigDecimal withdrawOutflow;
    private BigDecimal thirdTransferIn;
    private BigDecimal thirdTransferOut;
    private BigDecimal commissionOut;
    private BigDecimal vipRewardOut;
    private BigDecimal activityRewardOut;
}
