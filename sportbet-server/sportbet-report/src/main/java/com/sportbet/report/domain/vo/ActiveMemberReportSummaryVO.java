package com.sportbet.report.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ActiveMemberReportSummaryVO {
    private Integer totalNewMembers;
    private Integer totalActiveMembers;
    private BigDecimal totalDeposit;
    private BigDecimal totalBetAmount;
}
