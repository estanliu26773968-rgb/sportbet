package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MatchSchedulerTrackVO {

    private Long matchId;
    private String schedulerPhase;
    private Integer dbMatchStatus;
    private String dbMatchStatusDesc;
    private LocalDateTime liveStartedAt;
    private LocalDateTime lastLiveTickAt;
    private LocalDateTime finishedAt;
    private LocalDateTime settledAt;
}
