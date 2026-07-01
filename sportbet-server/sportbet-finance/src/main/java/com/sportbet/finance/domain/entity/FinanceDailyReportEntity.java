package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("finance_daily_report")
public class FinanceDailyReportEntity {
    @TableId
    private Long id;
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
