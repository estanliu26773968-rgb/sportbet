package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AgentInfoVO {

    private Long agentId;
    private Long userId;
    private String agentCode;
    private String agentLevel;
    private String agentLevelDesc;
    private Long parentAgentId;
    private String agentPath;
    private String inviteCode;
    private BigDecimal commissionRate;
    private Integer teamCount;
    private BigDecimal totalBetAmount;
    private BigDecimal totalCommission;
}
