package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminPaymentChannelVO {

    private Long channelId;
    private String channelCode;
    private String channelName;
    private String channelType;
    private String channelTypeDesc;
    private String direction;
    private String merchantId;
    private String apiKeyMasked;
    private String callbackUrl;
    private String settlementType;
    private BigDecimal feeRate;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private Integer status;
    private String statusDesc;
    private String configJson;
    private LocalDateTime updatedAt;
}
