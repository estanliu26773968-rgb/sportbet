package com.sportbet.finance.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinanceManualAdjustDTO {
    private Long userId;
    private String direction;
    private BigDecimal amount;
    private String currency;
    private String reason;
}
