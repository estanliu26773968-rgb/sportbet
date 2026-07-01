package com.sportbet.payment.mq;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class PaymentMessage implements Serializable {

    private String messageId;
    private String eventType;
    private String orderNo;
    private Long userId;
    private Long channelId;
    private String channelCode;
    private BigDecimal amount;
    private String callbackId;
    private Long ledgerId;
    private String idempotentKey;
}
