package com.sportbet.agent.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("agent_report")
public class AgentReport {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long agentId;

    private LocalDate reportDate;

    private Integer betUserCount;

    private BigDecimal betAmount;

    private BigDecimal winLossAmount;

    private BigDecimal commissionAmount;

    private Integer totalBetUserCount;

    private BigDecimal totalBetAmount;

    private BigDecimal totalWinLossAmount;

    private BigDecimal totalCommissionAmount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
