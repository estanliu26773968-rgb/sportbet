package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class VipClaimableRewardVO {
    private Long recordId;
    private String rewardType;
    private String rewardTypeLabel;
    private BigDecimal rewardAmount;
    private String rewardPeriod;
    private String status;
    private String statusLabel;
    private Boolean canClaim;
}
