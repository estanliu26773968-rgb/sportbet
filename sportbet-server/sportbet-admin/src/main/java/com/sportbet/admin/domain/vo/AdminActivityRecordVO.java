package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminActivityRecordVO {

    private Long recordId;
    private String recordNo;
    private Long activityId;
    private String activityCode;
    private String activityName;
    private Long userId;
    private BigDecimal targetAmount;
    private BigDecimal currentAmount;
    private BigDecimal rewardAmount;
    private Integer status;
    private String statusDesc;
    private String progressJson;
    private LocalDateTime createdAt;
    private LocalDateTime rewardedAt;
}
