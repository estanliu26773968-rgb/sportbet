package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ParlayOddsCalcVO {

    private Integer legCount;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
}
