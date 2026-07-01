package com.sportbet.sportsbook.parlay.mq;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ParlayMessage {

    private String messageId;
    private String eventType;
    private String orderNo;
    private Long userId;
    private String betType;
    private Integer betCount;
    private BigDecimal stakeAmount;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private String settleStatus;
    private BigDecimal actualWin;
}
