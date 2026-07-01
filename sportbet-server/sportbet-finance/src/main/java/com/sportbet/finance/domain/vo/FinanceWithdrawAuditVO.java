package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FinanceWithdrawAuditVO {
    private Long id;
    private String auditNo;
    private String orderNo;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal actualAmount;
    private String withdrawMethod;
    private String accountInfo;
    private String auditStatus;
    private String auditStatusLabel;
    private String riskStatus;
    private LocalDateTime applyTime;
    private LocalDateTime auditTime;
    private String auditorName;
    private String payerName;
    private LocalDateTime paidTime;
    private String remark;
}
