package com.sportbet.slot.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_spin_record")
public class SlotSpinRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String spinNo;

    private Long sessionId;

    private Long userId;

    private Long gameId;

    private BigDecimal betAmount;

    private BigDecimal winAmount;

    private Integer isFreeSpin;

    private Integer freeSpinRemaining;

    private String resultSymbols;

    private Integer status;

    private Long debitLedgerId;

    private Long winLedgerId;

    private String providerTransactionId;

    private LocalDateTime createdAt;
}
