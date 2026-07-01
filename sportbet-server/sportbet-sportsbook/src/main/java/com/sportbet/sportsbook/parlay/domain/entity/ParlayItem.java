package com.sportbet.sportsbook.parlay.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sport_parlay_item")
public class ParlayItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long tenantId;

    private Long parlayOrderId;

    private String orderNo;

    private Integer legIndex;

    private Long matchId;

    private Long oddsId;

    private String marketType;

    private String selection;

    private BigDecimal handicap;

    private BigDecimal oddsValue;

    private Integer oddsVersion;

    private String result;

    private LocalDateTime createdAt;
}
