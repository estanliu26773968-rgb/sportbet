package com.sportbet.risk.limit.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("match_limit_config")
public class MatchLimitConfigEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long matchId;
    private BigDecimal matchMaxExposure;
    private BigDecimal matchMaxPayout;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
