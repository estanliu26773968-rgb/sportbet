package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("referral_reward_record")
public class ReferralRewardRecord {

    @TableId
    private Long id;
    private Long userId;
    private String username;
    private String statMonth;
    private Integer qualifiedDirectCount;
    private BigDecimal teamTurnover;
    private BigDecimal rewardAmount;
    private String status;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime auditedAt;
    private Long issuerId;
    private String issuerName;
    private LocalDateTime issuedAt;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
