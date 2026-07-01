package com.sportbet.sportsbook.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class SportsbookMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String bizNo;
    private Long userId;
    private Long matchId;
    private String betType;
    private BigDecimal amount;
    private Integer homeScore;
    private Integer awayScore;
    private String status;
}
