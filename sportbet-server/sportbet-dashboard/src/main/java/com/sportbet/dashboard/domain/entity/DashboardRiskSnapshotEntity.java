package com.sportbet.dashboard.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("dashboard_risk_snapshot")
public class DashboardRiskSnapshotEntity {
    @TableId
    private Long id;
    private LocalDate statDate;
    private Integer riskUserCount;
    private Integer frozenUserCount;
    private Integer abnormalTxCount;
    private Integer largeTxCount;
    private Integer arbitrageCount;
    private Integer scoreSafe;
    private Integer scoreLow;
    private Integer scoreMid;
    private Integer scoreHigh;
    private LocalDateTime createTime;
}
