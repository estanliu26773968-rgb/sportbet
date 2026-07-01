package com.sportbet.sportsbook.parlay.support;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ParlayCartLeg {

    private Long oddsId;
    private Long matchId;
    private String homeTeam;
    private String awayTeam;
    private String marketType;
    private String selection;
    private BigDecimal handicap;
    private BigDecimal oddsValue;
    private Integer oddsVersion;
    private String betType;
}
