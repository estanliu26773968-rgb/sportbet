package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_blacklist")
public class PromotionRewardBlacklist {

    @TableId
    private Long id;
    private Long userId;
    private String username;
    private Long activityId;
    private String reason;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createTime;
}
