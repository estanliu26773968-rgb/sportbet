package com.sportbet.activity.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("activity_record")
public class ActivityRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String recordNo;

    private Long activityId;

    private Long userId;

    private String progressJson;

    private BigDecimal targetAmount;

    private BigDecimal currentAmount;

    private BigDecimal rewardAmount;

    private Integer status;

    private Long ledgerId;

    private LocalDateTime createdAt;

    private LocalDateTime rewardedAt;
}
