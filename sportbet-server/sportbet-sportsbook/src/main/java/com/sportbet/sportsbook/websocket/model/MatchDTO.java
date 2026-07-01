package com.sportbet.sportsbook.websocket.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchDTO {

    private Long matchId;

    private String homeTeam;

    private String awayTeam;

    private String leagueName;

    /**
     * NOT_STARTED / LIVE / FINISHED
     */
    private String matchStatus;

    private int homeScore;

    private int awayScore;
}
