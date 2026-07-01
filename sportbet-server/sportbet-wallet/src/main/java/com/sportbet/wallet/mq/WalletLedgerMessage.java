package com.sportbet.wallet.mq;

import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class WalletLedgerMessage implements Serializable {

    private String messageId;
    private String operation;
    private String idempotentKey;
    private Long userId;
    private Long accountId;
    private AccountType accountType;
    private String currency;
    private String chainType;
    private LedgerBizType bizType;
    private String bizOrderNo;
    private BigDecimal amount;
    private BigDecimal winAmount;
    private SettleType settleType;
    private String remark;
}
