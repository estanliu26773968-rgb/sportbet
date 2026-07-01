package com.sportbet.crypto.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class CryptoMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String bizNo;
    private String txHash;
    private Long userId;
    private String chainType;
    private BigDecimal amount;
    private Integer confirmations;
}
