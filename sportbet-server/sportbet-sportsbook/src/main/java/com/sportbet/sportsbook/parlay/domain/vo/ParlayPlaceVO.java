package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ParlayPlaceVO {

    private String orderNo;
    private Integer betCount;
    private BigDecimal stakeAmount;
    private BigDecimal totalOdds;
    private BigDecimal potentialWin;
    private String status;
    private String statusDesc;
}
