package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_commission_config")
public class AgentCommissionConfigEntity {

    @TableId
    private Long id;
    private String configName;
    private String calcMode;
    private BigDecimal validBetWeight;
    private BigDecimal netLossWeight;
    private String settleCycle;
    private Integer maxAgentLevels;
    private Integer autoIssueEnabled;
    private String status;
    private LocalDateTime effectiveTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
