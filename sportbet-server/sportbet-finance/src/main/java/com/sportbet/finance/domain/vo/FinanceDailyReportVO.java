package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class FinanceDailyReportVO {
    private LocalDate reportDate;
    private BigDecimal totalRecharge;
    private BigDecimal totalWithdraw;
    private Integer rechargeUserCount;
    private Integer withdrawUserCount;
    private BigDecimal totalBetAmount;
    private BigDecimal totalWinLoss;
    private BigDecimal platformGgr;
    private BigDecimal platformNetProfit;
    private BigDecimal sportBet;
    private BigDecimal sportGgr;
    private BigDecimal lotteryBet;
    private BigDecimal lotteryGgr;
    private BigDecimal liveBet;
    private BigDecimal liveGgr;
    private BigDecimal slotBet;
    private BigDecimal slotGgr;
}
