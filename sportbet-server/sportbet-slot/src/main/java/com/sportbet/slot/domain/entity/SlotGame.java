package com.sportbet.slot.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_game")
public class SlotGame {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long providerId;

    private String gameCode;

    private String gameName;

    private String gameType;

    private BigDecimal rtp;

    private BigDecimal minBet;

    private BigDecimal maxBet;

    private Integer hasJackpot;

    private Integer hasFreeSpin;

    private BigDecimal jackpotPool;

    private String thumbnailUrl;

    private Integer status;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
