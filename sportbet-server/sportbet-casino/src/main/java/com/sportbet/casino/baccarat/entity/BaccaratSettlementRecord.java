package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baccarat_settlement_record")
public class BaccaratSettlementRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String settlementNo;

    private Long orderId;

    private String orderNo;

    private Long userId;

    private Long roundId;

    private String roundNo;

    private String gameResult;

    private BigDecimal totalStake;

    private BigDecimal totalPayout;

    private BigDecimal netAmount;

    private String settleResult;

    private Long settleLedgerId;

    private Integer status;

    private LocalDateTime createdAt;
}
