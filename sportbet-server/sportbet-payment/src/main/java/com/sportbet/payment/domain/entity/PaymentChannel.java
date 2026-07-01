package com.sportbet.payment.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment_channel")
public class PaymentChannel {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String channelCode;

    private String channelName;

    private String channelType;

    private String direction;

    private String merchantId;

    private String apiKey;

    private String callbackUrl;

    private String settlementType;

    private BigDecimal feeRate;

    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    private Integer status;

    private String configJson;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
