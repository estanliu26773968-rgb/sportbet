package com.sportbet.casino.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("casino_bet_order")
public class CasinoBetOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;

    private Long sessionId;

    private Long userId;

    private Long tableId;

    private Long providerId;

    private String roundNo;

    private String gameType;

    private String betAreas;

    private BigDecimal totalStake;

    private Integer status;

    private String settleResult;

    private BigDecimal winAmount;

    private Long freezeLedgerId;

    private Long settleLedgerId;

    private String clientIp;

    private LocalDateTime createdAt;

    private LocalDateTime settledAt;
}
