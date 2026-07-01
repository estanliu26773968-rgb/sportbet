package com.sportbet.risk.exposure.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ExposureLegDTO {
    private Long matchId;
    private Long oddsId;
    private String marketType;
    private String selection;
    private BigDecimal odds;
    /** Liability allocated to this leg (conservative: full parlay liability per leg). */
    private BigDecimal allocatedLiability;
}
