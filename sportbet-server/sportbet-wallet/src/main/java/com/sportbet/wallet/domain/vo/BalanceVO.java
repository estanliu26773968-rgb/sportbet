package com.sportbet.wallet.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BalanceVO {

    private Long accountId;
    private Long userId;
    private String accountType;
    private String currency;
    private String chainType;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private BigDecimal totalBalance;
}
