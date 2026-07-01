package com.sportbet.casino.baccarat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baccarat_statistics")
public class BaccaratStatistics {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private java.time.LocalDate statDate;

    private Long tableId;

    private String tableType;

    private BigDecimal betAmount;

    private BigDecimal payoutAmount;

    private BigDecimal ggr;

    private Integer bettorCount;

    private Integer betOrderCount;

    private Integer roundCount;

    private Integer onlinePeak;

    private LocalDateTime updatedAt;
}
