package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FinanceRiskMonitorVO {
    private Long id;
    private Long userId;
    private String username;
    private String riskType;
    private String riskTypeLabel;
    private Integer riskScore;
    private String riskReason;
    private BigDecimal relatedAmount;
    private String relatedOrderNo;
    private String status;
    private String statusLabel;
    private String handlerName;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
