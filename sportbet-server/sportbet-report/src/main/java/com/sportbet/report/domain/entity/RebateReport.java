package com.sportbet.report.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("rebate_report")
public class RebateReport {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private LocalDate statDate;
    private String productType;
    private BigDecimal betAmount;
    private BigDecimal validBetAmount;
    private BigDecimal rebateRate;
    private BigDecimal rebateAmount;
    private BigDecimal paidRebate;
    private BigDecimal pendingRebate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
