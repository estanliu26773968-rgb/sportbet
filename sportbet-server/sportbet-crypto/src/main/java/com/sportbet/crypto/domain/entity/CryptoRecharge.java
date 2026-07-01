package com.sportbet.crypto.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("usdt_recharge")
public class CryptoRecharge {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String rechargeNo;

    private Long userId;

    private Long addressId;

    private String chainType;

    private String txHash;

    private String fromAddress;

    private String toAddress;

    private BigDecimal amount;

    private Integer confirmations;

    private Integer requiredConfirmations;

    private Integer status;

    private Long ledgerId;

    private LocalDateTime confirmedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
