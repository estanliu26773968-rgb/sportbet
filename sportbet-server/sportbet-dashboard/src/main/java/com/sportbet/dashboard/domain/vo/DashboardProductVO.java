package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardProductVO {
    private String productType;
    private String productLabel;
    private Integer betCount;
    private BigDecimal betAmount;
    private BigDecimal payoutAmount;
    private BigDecimal ggrAmount;
}
