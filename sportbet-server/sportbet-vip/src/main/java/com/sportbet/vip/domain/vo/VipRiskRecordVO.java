package com.sportbet.vip.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class VipRiskRecordVO {
    private Long id;
    private Long userId;
    private String username;
    private String riskType;
    private String riskTypeLabel;
    private String riskReason;
    private Integer relatedCount;
    private String status;
    private String statusLabel;
    private String auditorName;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
}
