package com.sportbet.platform.feature.domain.dto;

import lombok.Data;

@Data
public class FeatureToggleSaveDTO {
    private Long id;
    private Long tenantId;
    private String featureKey;
    private String featureName;
    private Integer enabled;
    private String scopeType;
    private String scopeValue;
    private Integer defaultValue;
    private Integer priority;
    private String remark;
}
