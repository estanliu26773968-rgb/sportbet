package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AgentCommissionConfigVO {

    private Long id;
    private String configName;
    private String calcMode;
    private String calcModeLabel;
    private BigDecimal validBetWeight;
    private BigDecimal netLossWeight;
    private String settleCycle;
    private String settleCycleLabel;
    private Integer maxAgentLevels;
    private Boolean autoIssueEnabled;
    private String status;
    private LocalDateTime effectiveTime;
    private String remark;
}
