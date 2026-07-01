package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("risk_reconcile_log")
public class RiskReconcileLogEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private String reconcileType;
    private String targetKey;
    private BigDecimal mysqlCurrent;
    private BigDecimal mysqlReserved;
    private BigDecimal redisCurrent;
    private BigDecimal redisReserved;
    private BigDecimal diffAmount;
    private Integer autoFixed;
    private String fixAction;
    private LocalDateTime createdAt;
}
