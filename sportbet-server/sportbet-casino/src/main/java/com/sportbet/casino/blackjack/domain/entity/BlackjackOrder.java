package com.sportbet.casino.blackjack.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("blackjack_order")
public class BlackjackOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal betAmount;
    private BigDecimal effectiveBet;
    private BigDecimal winAmount;
    private BigDecimal totalMultiplier;
    private String status;
    private String settleStatus;
    private String playerOutcome;
    private Long freezeLedgerId;
    private Long settleLedgerId;
    private String idempotentKey;
    private String clientIp;
    private Long debugSeed;
    private String gameStateJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime settledAt;
}
