package com.sportbet.wallet.domain.vo;

import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.LedgerDirection;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class LedgerResult {

    private boolean success;
    private boolean duplicate;
    private String ledgerNo;
    private Long ledgerId;
    private Long accountId;
    private Long userId;
    private LedgerBizType bizType;
    private String bizOrderNo;
    private LedgerDirection direction;
    private BigDecimal amount;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private String idempotentKey;
    private String message;
}
