package com.sportbet.slot.reel.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_order")
public class SlotOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;
    private String orderNo;
    private Long userId;
    private String gameCode;
    private BigDecimal betAmount;
    private Integer reelCount;
    private Integer paylineCount;
    private BigDecimal totalMultiplier;
    private BigDecimal winAmount;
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
