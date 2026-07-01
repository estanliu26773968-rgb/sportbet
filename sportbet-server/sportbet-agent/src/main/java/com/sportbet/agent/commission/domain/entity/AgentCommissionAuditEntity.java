package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_commission_audit")
public class AgentCommissionAuditEntity {

    @TableId
    private Long id;
    private Long recordId;
    private String recordNo;
    private Long agentId;
    private String username;
    private String levelCode;
    private String settlePeriod;
    private BigDecimal commissionAmount;
    private String auditStatus;
    private Long auditorId;
    private String auditorName;
    private Long issuerId;
    private String issuerName;
    private LocalDateTime auditTime;
    private LocalDateTime issueTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
