package com.sportbet.agent.commission.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("agent_team_statistics")
public class AgentTeamStatisticsEntity {

    @TableId
    private Long id;
    private Long agentId;
    private Long userId;
    private LocalDate statDate;
    private Integer directCount;
    private Integer teamCount;
    private Integer todayNew;
    private Integer activeCount;
    private BigDecimal totalRecharge;
    private BigDecimal totalWithdraw;
    private BigDecimal totalBet;
    private BigDecimal totalWinLoss;
    private BigDecimal totalCommission;
    private BigDecimal pendingCommission;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
