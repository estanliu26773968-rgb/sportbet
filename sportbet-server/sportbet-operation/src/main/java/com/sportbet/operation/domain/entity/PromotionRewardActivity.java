package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("promotion_reward_activity")
public class PromotionRewardActivity {

    @TableId
    private Long id;
    private String activityName;
    private String activityCode;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String joinCondition;
    private Integer autoIssueEnabled;
    private Integer sortOrder;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
