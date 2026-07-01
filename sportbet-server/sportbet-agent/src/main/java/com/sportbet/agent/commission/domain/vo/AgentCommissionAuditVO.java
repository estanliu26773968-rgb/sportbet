package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AgentCommissionAuditVO {

    private Long id;
    private Long recordId;
    private String recordNo;
    private String username;
    private Long agentId;
    private String levelCode;
    private String settlePeriod;
    private BigDecimal validBetAmount;
    private BigDecimal netLossAmount;
    private BigDecimal commissionAmount;
    private String auditStatus;
    private String auditStatusLabel;
    private String auditorName;
    private String issuerName;
    private LocalDateTime auditTime;
    private LocalDateTime issueTime;
    private String remark;
    private LocalDateTime createTime;
}
