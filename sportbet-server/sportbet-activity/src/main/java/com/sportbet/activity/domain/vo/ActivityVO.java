package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ActivityVO {

    private Long activityId;
    private String activityCode;
    private String activityName;
    private String activityType;
    private String activityTypeDesc;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private String statusDesc;
    private Boolean joined;
    private BigDecimal currentProgress;
    private BigDecimal targetProgress;
    private Integer recordStatus;
}
