package com.sportbet.operation.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class PromotionRewardActivitySaveDTO {

    private Long id;
    private String activityName;
    private String activityCode;
    private String startTime;
    private String endTime;
    private String status;
    private String joinCondition;
    private Boolean autoIssueEnabled;
    private Integer sortOrder;
    private String remark;
    private List<PromotionRewardConfigSaveDTO> tiers;
    private PromotionRewardRiskRuleSaveDTO riskRule;
}
