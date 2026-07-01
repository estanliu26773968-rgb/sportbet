package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PromotionRewardProgressVO {

    private Long activityId;
    private String activityName;
    private Long countdownSeconds;
    private Integer directMemberCount;
    private Integer qualifiedCount;
    private String highestCompletedLevelName;
    private String nextLevelName;
    private Integer referralsGap;
    private BigDecimal estimatedRewardAmount;
    private List<PromotionRewardTierVO> tiers;
    private List<PromotionRewardRecordVO> claimedRecords;
}
