package com.sportbet.risk.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("risk_rule")
public class RiskRuleEntity {
    @TableId
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String dimension;
    private Integer scoreWeight;
    private String conditionJson;
    private String action;
    private Integer status;
    private Integer sortOrder;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
