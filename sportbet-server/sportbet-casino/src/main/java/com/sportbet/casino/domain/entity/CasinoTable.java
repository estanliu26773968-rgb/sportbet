package com.sportbet.casino.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("casino_table")
public class CasinoTable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long providerId;

    private String tableCode;

    private String tableName;

    private String gameType;

    private BigDecimal minBet;

    private BigDecimal maxBet;

    private String betLimitJson;

    private String dealerName;

    private String currentRoundNo;

    private Integer onlinePlayers;

    private String streamUrl;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
