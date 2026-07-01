package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_commission_record")
public class AgentCommissionRecordEntity {

    @TableId
    private Long id;
    private String recordNo;
    private Long agentId;
    private Long userId;
    private String username;
    private String levelCode;
    private String settlePeriod;
    private String settleCycle;
    private String gameCategory;
    private BigDecimal validBetAmount;
    private BigDecimal netLossAmount;
    private BigDecimal commissionRate;
    private BigDecimal commissionAmount;
    private String calcMode;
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
