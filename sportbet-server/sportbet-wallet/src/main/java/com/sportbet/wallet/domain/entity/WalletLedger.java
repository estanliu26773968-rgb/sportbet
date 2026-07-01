package com.sportbet.wallet.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("wallet_ledger")
public class WalletLedger {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String ledgerNo;

    private Long accountId;

    private Long userId;

    private String bizType;

    private String bizOrderNo;

    private String direction;

    private BigDecimal amount;

    private BigDecimal beforeAvailable;

    private BigDecimal afterAvailable;

    private BigDecimal beforeFrozen;

    private BigDecimal afterFrozen;

    private String remark;

    private Long operatorId;

    private LocalDateTime createdAt;
}
