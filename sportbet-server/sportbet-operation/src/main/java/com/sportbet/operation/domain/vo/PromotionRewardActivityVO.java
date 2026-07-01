package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PromotionRewardActivityVO {

    private Long id;
    private String activityName;
    private String activityCode;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String statusLabel;
    private String joinCondition;
    private Boolean autoIssueEnabled;
    private Integer sortOrder;
    private String remark;
    private Long countdownSeconds;
    private List<PromotionRewardConfigVO> tiers;
    private PromotionRewardRiskRuleVO riskRule;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
