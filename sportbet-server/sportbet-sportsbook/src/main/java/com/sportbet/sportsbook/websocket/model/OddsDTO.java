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
public class OddsDTO {

    private Long oddsId;

    private Long matchId;

    private String market;

    private String selection;

    private BigDecimal odds;

    /**
     * OPEN / SUSPENDED / CLOSED
     */
    private String status;

    private long version;
}
