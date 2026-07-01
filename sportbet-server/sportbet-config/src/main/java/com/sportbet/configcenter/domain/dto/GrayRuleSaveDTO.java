package com.sportbet.configcenter.domain.dto;

import lombok.Data;

@Data
public class GrayRuleSaveDTO {
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String featureKey;
    private String strategyType;
    private String strategyValue;
    private Integer enabled;
    private Integer priority;
    private Integer rollbackOnError;
}
