package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardAgentVO {
    private Integer agentCount;
    private Integer teamCount;
    private Integer todayNewAgents;
    private BigDecimal totalCommissionOut;
    private BigDecimal pendingCommission;
}
