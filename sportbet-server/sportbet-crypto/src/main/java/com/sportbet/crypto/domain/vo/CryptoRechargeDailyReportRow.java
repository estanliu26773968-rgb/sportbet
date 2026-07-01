package com.sportbet.crypto.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CryptoRechargeDailyReportRow {

    private LocalDate reportDate;
    private Long orderCount;
    private Long successCount;
    private BigDecimal orderAmount;
    private BigDecimal successAmount;
}
