package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class RewardVO {

    private String rewardNo;
    private String activityCode;
    private String activityName;
    private String rewardType;
    private BigDecimal rewardAmount;
    private BigDecimal turnoverRequirement;
    private BigDecimal turnoverCompleted;
    private Integer status;
    private String statusDesc;
    private LocalDate claimDate;
    private LocalDateTime rewardedAt;
}
