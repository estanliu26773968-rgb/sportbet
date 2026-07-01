package com.sportbet.platform.feature.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FeatureToggleVO {
    private Long id;
    private Long tenantId;
    private String featureKey;
    private String featureName;
    private Integer enabled;
    private String scopeType;
    private String scopeValue;
    private Integer defaultValue;
    private Integer priority;
    private LocalDateTime updateTime;
}
