package com.sportbet.activity.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("activity")
public class ActivityConfig {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String activityCode;

    private String activityName;

    private String activityType;

    private String description;

    private String rulesJson;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal budget;

    private BigDecimal usedBudget;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
