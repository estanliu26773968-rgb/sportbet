package com.sportbet.sportsbook.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bet_order")
public class BetOrder {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String orderNo;

    private Long userId;

    private String betType;

    private Integer betCount;

    private BigDecimal totalStake;

    private BigDecimal totalOdds;

    private BigDecimal potentialWin;

    private BigDecimal actualWin;

    private Integer status;

    private String settleResult;

    private Long freezeLedgerId;

    private Long settleLedgerId;

    private String clientIp;

    private String idempotentKey;

    private LocalDateTime createdAt;

    private LocalDateTime settledAt;
}
