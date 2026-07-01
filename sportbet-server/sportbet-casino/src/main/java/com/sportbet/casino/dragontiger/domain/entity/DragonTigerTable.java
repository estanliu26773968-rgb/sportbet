package com.sportbet.casino.dragontiger.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dragontiger_table")
public class DragonTigerTable {

    @TableId(type = IdType.INPUT)
    private Long id;
    private Long tenantId;
    private String tableCode;
    private String tableName;
    private BigDecimal minBet;
    private BigDecimal maxBet;
    private Integer status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
