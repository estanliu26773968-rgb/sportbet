package com.sportbet.activity.mq;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
public class ActivityMessage implements Serializable {

    private String messageId;
    private String eventType;
    private Long userId;
    private Long activityId;
    private String activityCode;
    private String rewardNo;
    private String bizRef;
    private BigDecimal amount;
    private String sourceType;
}
