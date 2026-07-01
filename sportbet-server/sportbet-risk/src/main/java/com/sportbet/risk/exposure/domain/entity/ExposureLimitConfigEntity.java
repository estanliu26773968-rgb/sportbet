package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exposure_limit_config")
public class ExposureLimitConfigEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private String scopeType;
    private String scopeKey;
    private BigDecimal maxExposure;
    private Integer enabled;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
