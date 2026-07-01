package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AdminDashboardVO {

    private String statDate;

    private Long todayNewUsers;
    private Long totalUsers;
    private Long frozenUserCount;

    private BigDecimal todayFiatRechargeAmount;
    private Long todayFiatRechargeCount;
    private BigDecimal todayUsdtRechargeAmount;
    private Long todayUsdtRechargeCount;

    private BigDecimal todayUsdtWithdrawAmount;
    private Long todayUsdtWithdrawCount;
    private Long pendingWithdrawAuditCount;

    private BigDecimal todaySportsBetAmount;
    private Long todaySportsBetCount;
    private BigDecimal todayCasinoBetAmount;
    private Long todayCasinoBetCount;
    private BigDecimal todaySlotBetAmount;
    private Long todaySlotBetCount;
    private BigDecimal todayLotteryBetAmount;
    private Long todayLotteryBetCount;
    private BigDecimal todayTotalBetAmount;
    private Long todayTotalBetCount;

    private List<AdminOrderSummaryVO> recentFiatRecharges;
    private List<AdminOrderSummaryVO> recentWithdraws;
}
