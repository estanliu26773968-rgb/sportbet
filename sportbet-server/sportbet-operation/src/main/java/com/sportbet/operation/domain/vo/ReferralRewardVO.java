package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ReferralRewardVO {

    private Long id;
    private String username;
    private Long userId;
    private Integer qualifiedDirectCount;
    private BigDecimal teamTurnover;
    private BigDecimal rewardAmount;
    private String statMonth;
    private String status;
    private String statusLabel;
    private String auditorName;
    private LocalDateTime auditedAt;
    private LocalDateTime issuedAt;
    private String remark;
}
