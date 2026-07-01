package com.sportbet.risk.limit.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("league_limit_config")
public class LeagueLimitConfigEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long leagueId;
    private BigDecimal leagueMaxExposure;
    private BigDecimal leagueMaxPayout;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
