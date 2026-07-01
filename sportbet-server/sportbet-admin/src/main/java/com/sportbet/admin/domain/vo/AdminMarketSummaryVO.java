package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminMarketSummaryVO {

    private Long matchId;
    private String leagueName;
    private String homeTeam;
    private String awayTeam;
    private String marketType;
    private String marketTypeDesc;
    private Long oddsCount;
    private Long openCount;
    private Long suspendedCount;
    private Long closedCount;
}
