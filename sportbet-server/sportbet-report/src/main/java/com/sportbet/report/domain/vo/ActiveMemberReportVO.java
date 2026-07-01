package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class ActiveMemberReportVO {
    private LocalDate statDate;
    private Integer newMemberCount;
    private Integer activeMemberCount;
    private Integer firstDepositCount;
    private Integer betMemberCount;
    private Integer depositMemberCount;
    private BigDecimal totalDeposit;
    private BigDecimal totalWithdraw;
    private BigDecimal totalBetAmount;
    private BigDecimal totalWinLoss;
}
