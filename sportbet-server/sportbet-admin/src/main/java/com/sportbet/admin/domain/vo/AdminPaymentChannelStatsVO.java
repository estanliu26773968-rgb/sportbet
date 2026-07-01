package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminPaymentChannelStatsVO {

    private Long channelId;
    private String channelCode;
    private String channelName;
    private String channelType;
    private String channelTypeDesc;
    private String direction;
    private Integer status;
    private String statusDesc;
    private BigDecimal feeRate;
    private Long orderCount;
    private Long successCount;
    private Long failCount;
    private Long pendingCount;
    private BigDecimal totalAmount;
    private BigDecimal successAmount;
    private BigDecimal successFee;
    private BigDecimal successRate;
}
