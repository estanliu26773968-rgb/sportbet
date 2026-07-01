package com.sportbet.platform.feature.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("feature_toggle")
public class FeatureToggleEntity {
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
