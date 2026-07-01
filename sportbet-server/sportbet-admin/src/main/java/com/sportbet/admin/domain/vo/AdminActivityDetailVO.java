package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminActivityDetailVO {

    private Long activityId;
    private String activityCode;
    private String activityName;
    private String activityType;
    private String activityTypeDesc;
    private String description;
    private String rulesJson;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal budget;
    private BigDecimal usedBudget;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
