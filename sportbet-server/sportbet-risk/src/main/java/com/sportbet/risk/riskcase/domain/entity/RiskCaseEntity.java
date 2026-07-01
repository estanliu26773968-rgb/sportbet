package com.sportbet.risk.riskcase.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("risk_case")
public class RiskCaseEntity {
    @TableId
    private Long id;
    private String caseNo;
    private Long tenantId;
    private Long userId;
    private String username;
    private String bizType;
    private String bizOrderNo;
    private Integer riskScore;
    private String decision;
    private String hitRulesJson;
    private String status;
    private Long reviewerId;
    private String reviewerName;
    private String reviewRemark;
    private String clientIp;
    private String deviceId;
    private Long matchId;
    private Long marketId;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
