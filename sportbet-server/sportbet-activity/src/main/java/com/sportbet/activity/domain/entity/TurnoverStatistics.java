package com.sportbet.activity.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("turnover_statistics")
public class TurnoverStatistics {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String sourceType;

    private LocalDate statDate;

    private Long activityId;

    private BigDecimal dailyAmount;

    private BigDecimal totalAmount;

    private LocalDateTime updatedAt;
}
