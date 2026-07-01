package com.sportbet.sportsbook.parlay.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sport_parlay_order")
public class ParlayOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String orderNo;

    private Long userId;

    private String betType;

    private Integer betCount;

    private BigDecimal stakeAmount;

    private BigDecimal totalOdds;

    private BigDecimal potentialWin;

    private BigDecimal actualWin;

    private String status;

    private String settleStatus;

    private Long freezeLedgerId;

    private Long settleLedgerId;

    private String idempotentKey;

    private String clientIp;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime settledAt;
}
