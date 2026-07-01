package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ParlaySlipVO {

    private Integer legCount;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private List<ParlaySlipLegVO> legs;
}
