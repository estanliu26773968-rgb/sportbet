package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_config")
public class PromotionRewardConfig {

    @TableId
    private Long id;
    private Long activityId;
    private String levelName;
    private Integer requiredReferrals;
    private BigDecimal requiredTurnover;
    private BigDecimal rewardAmount;
    private Integer sortOrder;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
