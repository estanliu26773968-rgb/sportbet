package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminAgentVO {

    private Long agentId;
    private Long userId;
    private String agentCode;
    private String agentLevel;
    private Long parentAgentId;
    private String agentPath;
    private Integer teamCount;
    private BigDecimal totalBetAmount;
    private BigDecimal totalCommission;
}
