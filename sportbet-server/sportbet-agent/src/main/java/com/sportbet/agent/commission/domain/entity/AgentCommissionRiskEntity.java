package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agent_commission_risk")
public class AgentCommissionRiskEntity {

    @TableId
    private Long id;
    private Long agentId;
    private String username;
    private String riskType;
    private String riskReason;
    private Integer relatedCount;
    private String status;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime reviewTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
