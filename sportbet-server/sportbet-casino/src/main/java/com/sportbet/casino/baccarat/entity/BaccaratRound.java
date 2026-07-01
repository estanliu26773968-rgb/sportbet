package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baccarat_round")
public class BaccaratRound {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private Long tableId;

    private String roundNo;

    private Integer shoeNo;

    private Integer roundIndex;

    private String status;

    private Integer betSeconds;

    private LocalDateTime countdownEndAt;

    private Integer bankerPoint;

    private Integer playerPoint;

    private String result;

    private Integer bankerPair;

    private Integer playerPair;

    private Integer luckySix;

    private String cardsJson;

    private BigDecimal totalBetAmount;

    private BigDecimal totalPayoutAmount;

    private Integer bettorCount;

    private LocalDateTime startedAt;

    private LocalDateTime bettingClosedAt;

    private LocalDateTime dealtAt;

    private LocalDateTime settledAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
