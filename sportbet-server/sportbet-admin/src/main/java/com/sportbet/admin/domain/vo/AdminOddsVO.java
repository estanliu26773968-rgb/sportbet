package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminOddsVO {

    private Long oddsId;
    private Long matchId;
    private String leagueName;
    private String homeTeam;
    private String awayTeam;
    private String marketType;
    private String marketTypeDesc;
    private String betType;
    private String selection;
    private String selectionDesc;
    private BigDecimal handicap;
    private BigDecimal odds;
    private Integer status;
    private String statusDesc;
    private Integer version;
}
