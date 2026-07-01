package com.sportbet.sportsbook.websocket.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OddsUpdatePayload {

    private Long matchId;

    private Long oddsId;

    private String market;

    private String selection;

    private BigDecimal odds;

    private BigDecimal prevOdds;

    private String status;

    private long version;
}
