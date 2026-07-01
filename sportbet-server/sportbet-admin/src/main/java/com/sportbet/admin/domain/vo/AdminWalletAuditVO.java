package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminWalletAuditVO {

    private Long userId;
    private Long accountId;
    private String accountType;
    private String currency;
    private String chainType;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private BigDecimal ledgerAvailableBalance;
    private BigDecimal ledgerFrozenBalance;
    private BigDecimal diffAvailableAmount;
    private BigDecimal diffFrozenAmount;
    private BigDecimal diffAmount;
    private Boolean consistent;
    private String remark;
}
