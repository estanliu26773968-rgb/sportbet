package com.sportbet.payment.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("recharge_order")
public class RechargeOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long channelId;

    private String channel;

    private BigDecimal amount;

    private BigDecimal actualAmount;

    private BigDecimal fee;

    private String currency;

    private Integer status;

    private String channelOrderNo;

    private String payUrl;

    private LocalDateTime expireAt;

    private LocalDateTime paidAt;

    private LocalDateTime successAt;

    private Long ledgerId;

    private String clientIp;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
