package com.sportbet.platform.settlement.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SettlementBatchVO {
    private Long id;
    private String batchNo;
    private String settleType;
    private LocalDate settleDate;
    private Integer totalCount;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime finishTime;
}
