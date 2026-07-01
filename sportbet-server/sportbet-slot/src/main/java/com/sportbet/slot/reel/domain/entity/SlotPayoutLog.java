package com.sportbet.slot.reel.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_payout_log")
public class SlotPayoutLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String orderNo;
    private Integer paylineIndex;
    private String symbolCode;
    private Integer matchCount;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
    private LocalDateTime createdAt;
}
