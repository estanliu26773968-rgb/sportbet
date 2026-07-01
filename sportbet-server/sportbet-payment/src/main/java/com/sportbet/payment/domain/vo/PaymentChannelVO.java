package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@Schema(description = "支付渠道")
public class PaymentChannelVO {

    private Long channelId;
    private String channelCode;
    private String channelName;
    private String channelType;
    private BigDecimal feeRate;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private String settlementType;
}
