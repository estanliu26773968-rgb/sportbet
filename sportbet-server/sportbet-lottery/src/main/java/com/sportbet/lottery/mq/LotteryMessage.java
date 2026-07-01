package com.sportbet.lottery.mq;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class LotteryMessage {

    private String messageId;
    private String issueNo;
    private String lotteryType;
    private String drawNumbers;
    private String callbackId;
    private String orderNo;
    private String chaseNo;
    private Long userId;
    private BigDecimal amount;
}
