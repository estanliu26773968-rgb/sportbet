package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PromotionRewardRiskRecordVO {

    private Long id;
    private String username;
    private Long userId;
    private Long activityId;
    private String activityName;
    private String riskType;
    private String riskTypeLabel;
    private String riskReason;
    private Integer relatedAccountCount;
    private Integer deviceCount;
    private Integer ipCount;
    private String status;
    private String statusLabel;
    private String source;
    private String auditorName;
    private LocalDateTime reviewTime;
    private String remark;
    private LocalDateTime createTime;
}
