package com.sportbet.slot.reel.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("slot_symbol_config")
public class SlotSymbolConfig {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String gameCode;
    private String symbolCode;
    private String symbolType;
    private Integer weight;
    private BigDecimal payoutX3;
    private BigDecimal payoutX4;
    private BigDecimal payoutX5;
    private Integer enabled;
    private LocalDateTime createdAt;
}
