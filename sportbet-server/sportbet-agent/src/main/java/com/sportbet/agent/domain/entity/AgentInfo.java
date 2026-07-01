package com.sportbet.agent.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_info")
public class AgentInfo {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String agentCode;

    private String agentLevel;

    private Integer level;

    private Long parentAgentId;

    private String agentPath;

    private BigDecimal commissionRate;

    private Integer teamCount;

    private BigDecimal totalBetAmount;

    private BigDecimal totalCommission;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
