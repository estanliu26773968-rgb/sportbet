package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BetDetailVO {

    private Long detailId;
    private Long matchId;
    private String homeTeam;
    private String awayTeam;
    private String marketType;
    private String selection;
    private BigDecimal handicap;
    private BigDecimal oddsValue;
    private BigDecimal stake;
    private String result;
}
