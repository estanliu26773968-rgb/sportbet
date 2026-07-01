package com.sportbet.agent.commission.domain.dto;

import lombok.Data;

@Data
public class AgentCommissionAuditQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String username;
    private Long agentId;
    private String settlePeriod;
    private String auditStatus;

    public int resolvePage() {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    public int resolveSize() {
        return pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 200);
    }
}
