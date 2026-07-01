package com.sportbet.agent.commission.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AgentTeamReportVO {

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
    private List<AgentTeamMemberVO> members;
}
