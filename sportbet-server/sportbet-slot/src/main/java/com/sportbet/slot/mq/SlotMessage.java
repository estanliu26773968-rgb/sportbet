package com.sportbet.slot.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class SlotMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String bizNo;
    private Long userId;
    private Long sessionId;
    private String spinNo;
    private String providerTxId;
    private BigDecimal amount;
    private String gameResult;
    private BigDecimal winAmount;
}
