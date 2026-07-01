package com.sportbet.payment.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "充值订单")
public class RechargeOrderVO {

    private String orderNo;
    private Long userId;
    private String channelCode;
    private String channelName;
    private BigDecimal amount;
    private BigDecimal actualAmount;
    private BigDecimal fee;
    private String currency;
    private Integer status;
    private String statusDesc;
    private String channelOrderNo;
    private String payUrl;
    private LocalDateTime expireAt;
    private LocalDateTime paidAt;
    private Long ledgerId;
    private LocalDateTime createdAt;
}
