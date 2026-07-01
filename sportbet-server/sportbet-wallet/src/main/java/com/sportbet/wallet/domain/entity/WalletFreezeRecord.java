package com.sportbet.wallet.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("wallet_freeze")
public class WalletFreezeRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String freezeNo;

    private Long accountId;

    private Long userId;

    private String bizType;

    private String bizOrderNo;

    private BigDecimal amount;

    private Integer status;

    private Long ledgerId;

    private Long unfreezeLedgerId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
