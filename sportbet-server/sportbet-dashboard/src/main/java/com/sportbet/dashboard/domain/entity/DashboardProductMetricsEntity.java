package com.sportbet.dashboard.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("dashboard_product_metrics")
public class DashboardProductMetricsEntity {
    @TableId
    private Long id;
    private LocalDate statDate;
    private String productType;
    private Integer betCount;
    private BigDecimal betAmount;
    private BigDecimal payoutAmount;
    private BigDecimal ggrAmount;
    private LocalDateTime createTime;
}
