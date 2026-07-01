package com.sportbet.sportsbook.websocket.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchUpdatePayload {

    private Long matchId;

    private String matchStatus;

    private int homeScore;

    private int awayScore;
}
