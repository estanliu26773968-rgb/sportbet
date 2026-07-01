package com.sportbet.sportsbook.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bet_detail")
public class BetDetail {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long betOrderId;

    private String orderNo;

    private Long matchId;

    private Long oddsId;

    private String marketType;

    private String selection;

    private BigDecimal handicap;

    private BigDecimal oddsValue;

    private Integer oddsVersion;

    private BigDecimal stake;

    private String result;

    private LocalDateTime createdAt;
}
