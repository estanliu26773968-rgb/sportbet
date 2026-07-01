package com.sportbet.payment.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentChannelStatsRow {

    private Long channelId;
    private Long orderCount;
    private Long successCount;
    private Long failCount;
    private Long pendingCount;
    private BigDecimal totalAmount;
    private BigDecimal successAmount;
    private BigDecimal successFee;
}
