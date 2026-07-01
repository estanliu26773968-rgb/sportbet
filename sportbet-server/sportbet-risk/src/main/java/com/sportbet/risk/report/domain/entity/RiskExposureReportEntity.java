package com.sportbet.risk.report.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("risk_exposure_report")
public class RiskExposureReportEntity {
    @TableId
    private Long id;
    private Long tenantId;
    private LocalDate reportDate;
    private String dimensionType;
    private String dimensionId;
    private String dimensionName;
    private BigDecimal betAmount;
    private BigDecimal payoutAmount;
    private BigDecimal currentExposure;
    private BigDecimal maxExposure;
    private BigDecimal reservedExposure;
    private BigDecimal utilizationRate;
    private String periodType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
