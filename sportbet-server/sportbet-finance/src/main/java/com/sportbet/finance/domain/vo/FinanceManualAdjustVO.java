package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FinanceManualAdjustVO {
    private Long id;
    private String adjustNo;
    private Long userId;
    private String username;
    private String direction;
    private String directionLabel;
    private BigDecimal amount;
    private BigDecimal beforeBalance;
    private BigDecimal afterBalance;
    private String currency;
    private String reason;
    private String status;
    private String statusLabel;
    private String operatorName;
    private String approverName;
    private LocalDateTime approveTime;
    private LocalDateTime executeTime;
    private LocalDateTime createTime;
}
