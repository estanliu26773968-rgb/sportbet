package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ParlaySlipLegVO {

    private Long oddsId;
    private Long matchId;
    private String homeTeam;
    private String awayTeam;
    private String marketType;
    private String selection;
    private BigDecimal handicap;
    private BigDecimal oddsValue;
    private Integer oddsVersion;
}
