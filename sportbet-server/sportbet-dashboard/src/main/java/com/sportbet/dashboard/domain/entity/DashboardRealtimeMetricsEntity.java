package com.sportbet.dashboard.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dashboard_realtime_metrics")
public class DashboardRealtimeMetricsEntity {
    @TableId
    private Long id;
    private LocalDateTime snapshotTime;
    private Integer onlineUsers;
    private Integer newUsersToday;
    private Integer loginUsersToday;
    private Integer activeUsersToday;
    private Integer firstRechargeToday;
    private BigDecimal rechargeAmount;
    private BigDecimal withdrawAmount;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal winLossAmount;
    private BigDecimal ggrAmount;
    private BigDecimal netProfit;
    private String metricsJson;
    private LocalDateTime createTime;
}
