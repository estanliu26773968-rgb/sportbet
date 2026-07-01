package com.sportbet.casino.roulette.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("roulette_bet_item")
public class RouletteBetItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long orderId;
    private String orderNo;
    private String betType;
    private Integer betNumber;
    private BigDecimal betAmount;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
    private Integer hit;
    private LocalDateTime createdAt;
}
