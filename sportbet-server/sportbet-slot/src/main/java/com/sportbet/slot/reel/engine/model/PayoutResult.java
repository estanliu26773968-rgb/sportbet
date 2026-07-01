package com.sportbet.slot.reel.engine.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PayoutResult {

    private BigDecimal totalMultiplier;
    private BigDecimal winAmount;
    private List<PaylineHit> paylineHits;
    private int scatterCount;
    private int wildCount;
}
