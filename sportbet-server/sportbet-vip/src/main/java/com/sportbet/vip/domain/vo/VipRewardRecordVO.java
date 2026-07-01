package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VipRewardRecordVO {
    private Long id;
    private String recordNo;
    private Long userId;
    private String username;
    private String levelCode;
    private String rewardType;
    private String rewardTypeLabel;
    private BigDecimal rewardAmount;
    private String rewardPeriod;
    private String status;
    private String statusLabel;
    private LocalDateTime claimTime;
    private LocalDateTime issueTime;
    private String riskStatus;
}
