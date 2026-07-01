package com.sportbet.risk.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("risk_score_record")
public class RiskScoreRecordEntity {
    @TableId
    private Long id;
    private String recordNo;
    private Long userId;
    private String username;
    private String bizType;
    private String bizOrderNo;
    private Integer riskScore;
    private String decision;
    private String hitRulesJson;
    private String clientIp;
    private String deviceId;
    private LocalDateTime createTime;
}
