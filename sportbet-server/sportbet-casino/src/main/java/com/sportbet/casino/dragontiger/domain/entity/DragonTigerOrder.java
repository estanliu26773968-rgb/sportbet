package com.sportbet.casino.dragontiger.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dragontiger_order")
public class DragonTigerOrder {

    @TableId(type = IdType.INPUT)
    private Long id;
    private Long tenantId;
    private String orderNo;
    private Long userId;
    private Long tableId;
    private BigDecimal totalBet;
    private BigDecimal totalPayout;
    private String winner;
    private String dragonCard;
    private String tigerCard;
    private Integer dragonRank;
    private Integer tigerRank;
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
