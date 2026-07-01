package com.sportbet.slot.reel.engine.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PaylineHit {

    private int paylineIndex;
    private String symbolCode;
    private int matchCount;
    private BigDecimal multiplier;
}
