package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FinanceRechargeAuditVO {
    private Long id;
    private String auditNo;
    private String orderNo;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private BigDecimal actualAmount;
    private String payMethod;
    private String channelName;
    private String arrivalStatus;
    private String auditStatus;
    private String auditStatusLabel;
    private Integer riskFlag;
    private LocalDateTime submitTime;
    private LocalDateTime auditTime;
    private String auditorName;
    private String remark;
}
