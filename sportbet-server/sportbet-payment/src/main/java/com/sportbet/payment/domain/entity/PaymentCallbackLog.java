package com.sportbet.payment.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment_callback")
public class PaymentCallbackLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String callbackId;

    private String orderNo;

    private String channelCode;

    private String callbackType;

    private String rawBody;

    private BigDecimal parsedAmount;

    private Integer signValid;

    private Integer processStatus;

    private String errorMsg;

    private String clientIp;

    private LocalDateTime createdAt;

    private LocalDateTime processedAt;
}
