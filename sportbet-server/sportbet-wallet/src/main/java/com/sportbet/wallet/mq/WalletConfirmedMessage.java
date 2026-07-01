package com.sportbet.wallet.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class WalletConfirmedMessage implements Serializable {
    private String messageId;
    private String orderNo;
    private Long betOrderId;
    private Long userId;
    private Long ledgerId;
    private String operation;
    private String bizType;
    private BigDecimal amount;
    private boolean success;
    private String errorMsg;
    private String traceId;
}
