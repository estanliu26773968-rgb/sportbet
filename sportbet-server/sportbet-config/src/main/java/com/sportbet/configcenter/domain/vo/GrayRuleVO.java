package com.sportbet.configcenter.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class GrayRuleVO {
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String featureKey;
    private String strategyType;
    private String strategyValue;
    private Integer enabled;
    private Integer priority;
    private LocalDateTime updateTime;
}
