package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminWalletVO {

    private Long userId;
    private String accountType;
    private String currency;
    private String chainType;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private Integer status;
}
