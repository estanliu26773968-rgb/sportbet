package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PromotionRewardRecordVO {

    private Long id;
    private String username;
    private Long userId;
    private Long activityId;
    private String activityName;
    private Long configId;
    private String levelName;
    private Integer qualifiedCount;
    private BigDecimal totalTurnover;
    private BigDecimal rewardAmount;
    private String status;
    private String statusLabel;
    private LocalDateTime applyTime;
    private LocalDateTime reviewTime;
    private LocalDateTime issueTime;
    private String auditorName;
    private String remark;
}
