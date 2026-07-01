package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baccarat_table")
public class BaccaratTable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private String tableCode;

    private String tableName;

    private String tableType;

    private String hallCode;

    private BigDecimal minBet;

    private BigDecimal maxBet;

    private String betLimitJson;

    private String dealerName;

    private String currentRoundNo;

    private Integer onlinePlayers;

    private String streamUrl;

    private Integer status;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String createdBy;

    private String updatedBy;
}
