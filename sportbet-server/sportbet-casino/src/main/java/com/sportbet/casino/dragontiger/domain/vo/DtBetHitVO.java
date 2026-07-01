package com.sportbet.casino.dragontiger.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class DtBetHitVO {

    private String betType;
    private BigDecimal betAmount;
    private boolean hit;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
}
