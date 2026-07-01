package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class AdminRechargeReportVO {

    private LocalDate reportDate;
    private Long fiatOrderCount;
    private Long fiatSuccessCount;
    private BigDecimal fiatOrderAmount;
    private BigDecimal fiatSuccessAmount;
    private Long usdtOrderCount;
    private Long usdtSuccessCount;
    private BigDecimal usdtOrderAmount;
    private BigDecimal usdtSuccessAmount;
    private BigDecimal totalSuccessAmount;
}
