package com.sportbet.activity.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("reward_record")
public class RewardRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String rewardNo;

    private Long userId;

    private Long activityId;

    private Long activityRecordId;

    private String rewardType;

    private BigDecimal rewardAmount;

    private BigDecimal turnoverRequirement;

    private BigDecimal turnoverCompleted;

    private Integer status;

    private Long ledgerId;

    private String bizSource;

    private String bizRef;

    private LocalDate claimDate;

    private LocalDateTime createdAt;

    private LocalDateTime rewardedAt;
}
