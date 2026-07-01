package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baccarat_bet_order")
public class BaccaratBetOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String orderNo;

    private Long userId;

    private Long tableId;

    private Long roundId;

    private String roundNo;

    private String betAreasJson;

    private String settleAreasJson;

    private BigDecimal totalStake;

    private BigDecimal winAmount;

    private BigDecimal netAmount;

    private Integer status;

    private String settleResult;

    private Long freezeLedgerId;

    private Long settleLedgerId;

    private String idempotentKey;

    private String clientIp;

    private LocalDateTime createdAt;

    private LocalDateTime settledAt;

    private LocalDateTime updatedAt;
}
