package com.sportbet.casino.dragontiger.mq;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DragonTigerMessage {

    private String messageId;
    private String eventType;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private String winner;
    private String dragonCard;
    private String tigerCard;
    private String settleStatus;
    private Long debugSeed;
}
