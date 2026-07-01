package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_risk_record")
public class PromotionRewardRiskRecord {

    @TableId
    private Long id;
    private Long userId;
    private String username;
    private Long activityId;
    private String riskType;
    private String riskReason;
    private Integer relatedAccountCount;
    private Integer deviceCount;
    private Integer ipCount;
    private String status;
    private String source;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime reviewTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
