package com.sportbet.finance.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FinanceTransferVO {
    private Long id;
    private String transferNo;
    private Long userId;
    private String username;
    private String platform;
    private String direction;
    private String directionLabel;
    private BigDecimal amount;
    private String status;
    private String relatedOrderNo;
    private LocalDateTime transferTime;
}
