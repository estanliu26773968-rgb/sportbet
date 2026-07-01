package com.sportbet.risk.limit.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("market_limit_config")
public class MarketLimitConfigEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long oddsId;
    private BigDecimal marketMaxExposure;
    private BigDecimal marketMaxPayout;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
