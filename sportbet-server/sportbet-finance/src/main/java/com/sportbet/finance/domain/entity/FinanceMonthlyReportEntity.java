package com.sportbet.finance.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_monthly_report")
public class FinanceMonthlyReportEntity {
    @TableId
    private Long id;
    private String reportMonth;
    private BigDecimal totalRecharge;
    private BigDecimal totalWithdraw;
    private BigDecimal totalTurnover;
    private BigDecimal platformGgr;
    private BigDecimal platformNetProfit;
    private BigDecimal agentCommission;
    private BigDecimal vipReward;
    private BigDecimal activityReward;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
