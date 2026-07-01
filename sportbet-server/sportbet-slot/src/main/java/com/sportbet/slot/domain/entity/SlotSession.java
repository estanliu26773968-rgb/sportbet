package com.sportbet.slot.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_session")
public class SlotSession {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String sessionNo;

    private Long userId;

    private Long gameId;

    private Long providerId;

    private Integer status;

    private String providerSessionToken;

    private Integer freeSpinRemaining;

    private BigDecimal totalBet;

    private BigDecimal totalWin;

    private LocalDateTime startedAt;

    private LocalDateTime endedAt;

    private LocalDateTime expiredAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
