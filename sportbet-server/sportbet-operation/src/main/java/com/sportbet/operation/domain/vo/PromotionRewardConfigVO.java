package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PromotionRewardConfigVO {

    private Long id;
    private Long activityId;
    private String levelName;
    private Integer requiredReferrals;
    private BigDecimal requiredTurnover;
    private BigDecimal rewardAmount;
    private Integer sortOrder;
    private String status;
    private String statusLabel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
