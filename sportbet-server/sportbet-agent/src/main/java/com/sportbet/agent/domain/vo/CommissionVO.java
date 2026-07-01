package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CommissionVO {

    private String commissionNo;
    private Long userId;
    private String sourceOrderNo;
    private BigDecimal betAmount;
    private BigDecimal commissionRate;
    private BigDecimal commissionAmount;
    private String settlePeriod;
    private Integer status;
    private String statusDesc;
    private LocalDateTime createdAt;
    private LocalDateTime settledAt;
}
