package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("reward_issue_record")
public class RewardIssueRecord {

    @TableId
    private Long id;
    private String issueNo;
    private Long userId;
    private String username;
    private String rewardType;
    private BigDecimal rewardAmount;
    private String status;
    private Long issuerId;
    private String issuerName;
    private String relatedOrderNo;
    private String remark;
    private LocalDateTime issuedAt;
    private LocalDateTime createdAt;
}
