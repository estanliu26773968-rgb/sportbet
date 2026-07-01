package com.sportbet.wallet.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class LedgerVO {

    private String ledgerNo;
    private Long accountId;
    private Long userId;
    private String bizType;
    private String bizOrderNo;
    private String direction;
    private BigDecimal amount;
    private BigDecimal beforeAvailable;
    private BigDecimal afterAvailable;
    private BigDecimal beforeFrozen;
    private BigDecimal afterFrozen;
    private String remark;
    private LocalDateTime createdAt;
}
