package com.sportbet.casino.blackjack.mq;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BlackjackMessage {

    private String messageId;
    private String eventType;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal betAmount;
    private BigDecimal payoutAmount;
    private String status;
    private String settleStatus;
    private Long debugSeed;
}
