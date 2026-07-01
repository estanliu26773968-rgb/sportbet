package com.sportbet.payment.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("withdraw_order")
public class WithdrawOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long channelId;

    private BigDecimal amount;

    private BigDecimal fee;

    private BigDecimal actualAmount;

    private String currency;

    private String bankInfo;

    private Integer status;

    private Long auditUserId;

    private String auditRemark;

    private LocalDateTime auditAt;

    private String channelOrderNo;

    private Long freezeLedgerId;

    private Long debitLedgerId;

    private LocalDateTime paidAt;

    private LocalDateTime successAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
