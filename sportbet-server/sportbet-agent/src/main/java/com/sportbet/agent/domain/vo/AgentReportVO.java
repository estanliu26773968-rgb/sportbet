package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class AgentReportVO {

    private LocalDate reportDate;
    private Integer todayBetUserCount;
    private BigDecimal todayBetAmount;
    private BigDecimal todayWinLossAmount;
    private BigDecimal todayCommissionAmount;
    private Integer totalBetUserCount;
    private BigDecimal totalBetAmount;
    private BigDecimal totalWinLossAmount;
    private BigDecimal totalCommissionAmount;
}
