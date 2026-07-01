package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PromotionRewardStatsVO {

    private Long activityId;
    private String activityName;
    private String activityCode;
    private Integer participantCount;
    private Integer qualifiedCount;
    private Integer claimedCount;
    private Integer pendingReviewCount;
    private Integer issuedCount;
    private BigDecimal issuedAmount;
    private BigDecimal pendingAmount;
}
