package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ThirdGameBetSummaryVO {

    private BigDecimal totalBetAmount;
    private BigDecimal totalValidBet;
    private BigDecimal totalWinLoss;
    private BigDecimal totalRebate;
    private Long totalUsers;
}
