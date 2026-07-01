package com.sportbet.casino.roulette.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("roulette_order")
public class RouletteOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private Integer spinResult;
    private String resultColor;
    private String resultParity;
    private String resultDozen;
    private String status;
    private String settleStatus;
    private Long freezeLedgerId;
    private Long settleLedgerId;
    private String idempotentKey;
    private String clientIp;
    private Long debugSeed;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime settledAt;
}
