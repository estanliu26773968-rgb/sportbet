package com.sportbet.casino.roulette.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RlBetHitVO {

    private String betType;
    private Integer number;
    private BigDecimal betAmount;
    private boolean hit;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
}
