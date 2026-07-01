package com.sportbet.casino.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class CasinoMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String bizNo;
    private Long userId;
    private Long tableId;
    private String roundNo;
    private BigDecimal amount;
    private String gameResult;
    private String callbackId;
}
