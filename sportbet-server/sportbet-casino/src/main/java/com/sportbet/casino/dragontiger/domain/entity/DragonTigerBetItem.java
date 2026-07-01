package com.sportbet.casino.dragontiger.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dragontiger_bet_item")
public class DragonTigerBetItem {

    @TableId(type = IdType.INPUT)
    private Long id;
    private Long orderId;
    private String orderNo;
    private String betType;
    private BigDecimal betAmount;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
    private Integer hit;
    private LocalDateTime createdAt;
}
