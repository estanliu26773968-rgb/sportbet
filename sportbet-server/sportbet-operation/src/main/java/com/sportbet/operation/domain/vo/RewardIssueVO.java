package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RewardIssueVO {

    private String username;
    private Long userId;
    private String rewardType;
    private String rewardTypeLabel;
    private BigDecimal rewardAmount;
    private LocalDateTime issuedAt;
    private String issuerName;
    private String status;
    private String relatedOrderNo;
}
