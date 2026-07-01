package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_risk_rule")
public class PromotionRewardRiskRule {

    @TableId
    private Long id;
    private Long activityId;
    private Integer sameIpEnabled;
    private Integer sameIpThreshold;
    private Integer sameDeviceEnabled;
    private Integer sameDeviceThreshold;
    private Integer sameBankEnabled;
    private Integer sameBankThreshold;
    private Integer sameRealnameEnabled;
    private Integer sameRealnameThreshold;
    private Integer autoBlockEnabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
