package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PromotionRewardTierVO {

    private Long configId;
    private String levelName;
    private Integer requiredReferrals;
    private BigDecimal requiredTurnover;
    private BigDecimal rewardAmount;
    private Integer sortOrder;
    private Boolean achievementCompleted;
    private String achievementLabel;
    private String displayStatus;
    private String displayStatusLabel;
    private Long recordId;
    private Boolean canClaim;
}
