package com.sportbet.casino.baccarat.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class BaccaratMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String bizNo;
    private Long userId;
    private Long tableId;
    private Long roundId;
    private String roundNo;
    private BigDecimal amount;
    private String gameResult;
}
