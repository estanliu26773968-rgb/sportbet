package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("risk_reconcile_dead_letter")
public class RiskReconcileDeadLetterEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Integer shardId;
    private String targetKey;
    private String reconcileType;
    private String errorMessage;
    private String payloadJson;
    private Integer retryCount;
    private LocalDateTime createdAt;
}
