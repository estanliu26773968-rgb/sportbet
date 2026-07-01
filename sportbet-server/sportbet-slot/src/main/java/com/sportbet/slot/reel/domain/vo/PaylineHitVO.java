package com.sportbet.slot.reel.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PaylineHitVO {

    private Integer paylineIndex;
    private String symbolCode;
    private Integer matchCount;
    private BigDecimal multiplier;
    private BigDecimal payoutAmount;
}
