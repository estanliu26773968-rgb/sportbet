package com.sportbet.casino.roulette.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("roulette_spin_result")
public class RouletteSpinResult {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long orderId;
    private String orderNo;
    private Integer spinNumber;
    private String color;
    private String parity;
    private String dozen;
    private String hitItemsJson;
    private LocalDateTime createdAt;
}
