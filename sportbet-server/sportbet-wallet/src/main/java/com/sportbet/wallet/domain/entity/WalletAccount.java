package com.sportbet.wallet.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("wallet_account")
public class WalletAccount {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private Long userId;

    private String accountType;

    private String currency;

    private String chainType;

    private BigDecimal availableBalance;

    private BigDecimal frozenBalance;

    @Version
    private Integer version;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
