package com.sportbet.dashboard.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("dashboard_daily_snapshot")
public class DashboardDailySnapshotEntity {
    @TableId
    private Long id;
    private LocalDate statDate;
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
