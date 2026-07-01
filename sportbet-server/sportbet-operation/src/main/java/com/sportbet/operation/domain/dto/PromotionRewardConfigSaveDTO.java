package com.sportbet.operation.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PromotionRewardConfigSaveDTO {

    private Long id;
    private Long activityId;
    private String levelName;
    private Integer requiredReferrals;
    private BigDecimal requiredTurnover;
    private BigDecimal rewardAmount;
    private Integer sortOrder;
    private String status;
    private String startTime;
    private String endTime;
    private String remark;
}
