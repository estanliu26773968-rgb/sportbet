package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MatchVO {

    private Long matchId;
    private String sportType;
    private String leagueName;
    private String homeTeam;
    private String awayTeam;
    private Integer homeScore;
    private Integer awayScore;
    private Integer matchStatus;
    private String matchStatusDesc;
    private Integer betStatus;
    private String betStatusDesc;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
