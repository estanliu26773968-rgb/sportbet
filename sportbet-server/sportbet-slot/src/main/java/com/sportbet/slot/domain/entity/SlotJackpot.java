package com.sportbet.slot.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("jackpot_record")
public class SlotJackpot {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String jackpotNo;

    private Long gameId;

    private Long userId;

    private Long spinId;

    private String jackpotType;

    private BigDecimal jackpotAmount;

    private BigDecimal poolBefore;

    private BigDecimal poolAfter;

    private Integer status;

    private Long ledgerId;

    private LocalDateTime createdAt;

    private LocalDateTime paidAt;
}
