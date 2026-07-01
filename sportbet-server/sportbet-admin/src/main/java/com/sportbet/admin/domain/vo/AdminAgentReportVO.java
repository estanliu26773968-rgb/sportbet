package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class AdminAgentReportVO {

    private Long agentId;
    private String agentCode;
    private LocalDate reportDate;
    private Integer betUserCount;
    private BigDecimal betAmount;
    private BigDecimal winLossAmount;
    private BigDecimal commissionAmount;
}
