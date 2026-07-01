package com.sportbet.casino.dragontiger.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("dragontiger_result")
public class DragonTigerResult {

    @TableId(type = IdType.INPUT)
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long tableId;
    private String winner;
    private String dragonCard;
    private String tigerCard;
    private Integer dragonRank;
    private Integer tigerRank;
    private Integer dragonRed;
    private Integer tigerRed;
    private LocalDateTime createdAt;
}
