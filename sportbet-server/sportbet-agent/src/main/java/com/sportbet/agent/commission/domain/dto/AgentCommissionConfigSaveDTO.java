package com.sportbet.agent.commission.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AgentCommissionConfigSaveDTO {

    private Long id;
    private String configName;
    private String calcMode;
    private BigDecimal validBetWeight;
    private BigDecimal netLossWeight;
    private String settleCycle;
    private Integer maxAgentLevels;
    private Boolean autoIssueEnabled;
    private String status;
    private String effectiveTime;
    private String remark;
}
