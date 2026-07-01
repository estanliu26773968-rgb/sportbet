package com.sportbet.sportsbook.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("odds_info")
public class OddsInfo {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long matchId;

    private String externalId;

    private String marketType;

    private String betType;

    private String selection;

    private BigDecimal handicap;

    private BigDecimal odds;

    private Integer status;

    private Integer version;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
