package com.sportbet.risk.limit.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_limit_config")
public class UserLimitConfigEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private Long userId;
    private String currency;
    private BigDecimal dailyBetLimit;
    private BigDecimal dailyLossLimit;
    private BigDecimal dailyProfitLimit;
    private BigDecimal singleBetLimit;
    private BigDecimal singleParlayLimit;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
