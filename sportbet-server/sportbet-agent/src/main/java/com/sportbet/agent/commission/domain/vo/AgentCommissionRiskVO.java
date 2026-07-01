package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AgentCommissionRiskVO {

    private Long id;
    private Long agentId;
    private String username;
    private String riskType;
    private String riskTypeLabel;
    private String riskReason;
    private Integer relatedCount;
    private String status;
    private String statusLabel;
    private String auditorName;
    private LocalDateTime reviewTime;
    private String remark;
    private LocalDateTime createTime;
}
