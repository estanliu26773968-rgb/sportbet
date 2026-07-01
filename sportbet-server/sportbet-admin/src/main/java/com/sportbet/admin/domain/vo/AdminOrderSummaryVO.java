package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminOrderSummaryVO {

    private String orderNo;
    private Long userId;
    private String bizType;
    private BigDecimal amount;
    private BigDecimal winAmount;
    private Integer status;
    private String statusDesc;
    private String extraInfo;
    private LocalDateTime createdAt;
}
