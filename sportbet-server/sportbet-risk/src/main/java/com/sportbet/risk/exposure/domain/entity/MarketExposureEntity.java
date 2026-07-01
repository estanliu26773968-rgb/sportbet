package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("market_exposure")
public class MarketExposureEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long matchId;
    private Long oddsId;
    private String marketType;
    private String selection;
    private BigDecimal maxExposure;
    private BigDecimal currentExposure;
    private BigDecimal reservedExposure;
    private BigDecimal settledExposure;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
