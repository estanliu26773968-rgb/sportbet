package com.sportbet.casino.roulette.engine.model;

import com.sportbet.casino.roulette.domain.enums.RlBetType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RlLineResult {

    private RlBetType betType;
    private Integer betNumber;
    private BigDecimal betAmount;
    private boolean hit;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
}
