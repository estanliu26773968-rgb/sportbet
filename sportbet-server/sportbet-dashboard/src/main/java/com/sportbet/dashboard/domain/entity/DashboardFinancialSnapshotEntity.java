package com.sportbet.dashboard.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("dashboard_financial_snapshot")
public class DashboardFinancialSnapshotEntity {
    @TableId
    private Long id;
    private LocalDate statDate;
    private BigDecimal rechargeInflow;
    private BigDecimal withdrawOutflow;
    private BigDecimal thirdTransferIn;
    private BigDecimal thirdTransferOut;
    private BigDecimal commissionOut;
    private BigDecimal vipRewardOut;
    private BigDecimal activityRewardOut;
    private LocalDateTime createTime;
}
