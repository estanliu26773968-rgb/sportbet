package com.sportbet.configcenter.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gray_release_rule")
public class GrayReleaseRuleEntity {
    @TableId
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String featureKey;
    private String strategyType;
    private String strategyValue;
    private Integer enabled;
    private Integer priority;
    private Integer rollbackOnError;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
