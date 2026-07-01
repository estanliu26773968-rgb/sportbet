package com.sportbet.crypto.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("blockchain_tx")
public class BlockchainTx {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String txHash;

    private String chainType;

    private String txType;

    private String bizNo;

    private String fromAddress;

    private String toAddress;

    private BigDecimal amount;

    private Integer confirmations;

    private Long blockNumber;

    private LocalDateTime blockTime;

    private BigDecimal gasFee;

    private Integer status;

    private String rawData;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
