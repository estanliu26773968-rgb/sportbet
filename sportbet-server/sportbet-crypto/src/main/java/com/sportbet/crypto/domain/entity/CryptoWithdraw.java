package com.sportbet.crypto.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("usdt_withdraw")
public class CryptoWithdraw {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String withdrawNo;

    private Long userId;

    private String chainType;

    private String toAddress;

    private BigDecimal amount;

    private BigDecimal fee;

    private BigDecimal actualAmount;

    private String txHash;

    private Integer status;

    private Long auditUserId;

    private Long freezeLedgerId;

    private Long debitLedgerId;

    private String failReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
