package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_record")
public class PromotionRewardRecord {

    @TableId
    private Long id;
    private Long userId;
    private String username;
    private Long configId;
    private Long activityId;
    private String levelName;
    private Integer qualifiedCount;
    private BigDecimal totalTurnover;
    private BigDecimal rewardAmount;
    private String status;
    private LocalDateTime applyTime;
    private LocalDateTime reviewTime;
    private LocalDateTime issueTime;
    private Long auditorId;
    private String auditorName;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
