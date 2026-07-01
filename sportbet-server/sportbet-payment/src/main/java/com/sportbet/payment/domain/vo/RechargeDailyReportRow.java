package com.sportbet.payment.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RechargeDailyReportRow {

    private LocalDate reportDate;
    private Long orderCount;
    private Long successCount;
    private BigDecimal orderAmount;
    private BigDecimal successAmount;
}
