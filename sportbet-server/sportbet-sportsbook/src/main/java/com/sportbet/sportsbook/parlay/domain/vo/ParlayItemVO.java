package com.sportbet.sportsbook.parlay.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ParlayItemVO {

    private Long itemId;
    private Integer legIndex;
    private Long matchId;
    private String homeTeam;
    private String awayTeam;
    private Long oddsId;
    private String marketType;
    private String marketTypeDesc;
    private String selection;
    private String selectionDesc;
    private BigDecimal handicap;
    private BigDecimal oddsValue;
    private Integer oddsVersion;
    private String result;
    private String resultDesc;
}
