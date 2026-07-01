package com.sportbet.slot.reel.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class ReelSlotMessage implements Serializable {

    private String orderNo;
    private Long userId;
    private String gameCode;
    private BigDecimal betAmount;
    private BigDecimal winAmount;
    private String settleStatus;
}
