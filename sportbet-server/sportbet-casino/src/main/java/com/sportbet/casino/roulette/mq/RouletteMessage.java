package com.sportbet.casino.roulette.mq;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RouletteMessage {

    private String messageId;
    private String eventType;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private Integer spinResult;
    private String settleStatus;
    private Long debugSeed;
}
