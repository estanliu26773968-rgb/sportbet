package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("vip_reward_record")
public class VipRewardRecordEntity {
    @TableId
    private Long id;
    private String recordNo;
    private Long userId;
    private String username;
    private String levelCode;
    private String rewardType;
    private BigDecimal rewardAmount;
    private String rewardPeriod;
    private String status;
    private LocalDateTime claimTime;
    private LocalDateTime issueTime;
    private Long issuerId;
    private String issuerName;
    private String riskStatus;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
