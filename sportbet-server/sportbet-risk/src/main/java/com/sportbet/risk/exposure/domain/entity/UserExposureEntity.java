package com.sportbet.risk.exposure.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_exposure")
public class UserExposureEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long userId;
    private String currency;
    private BigDecimal maxExposure;
    private BigDecimal currentExposure;
    private BigDecimal reservedExposure;
    private BigDecimal settledExposure;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
