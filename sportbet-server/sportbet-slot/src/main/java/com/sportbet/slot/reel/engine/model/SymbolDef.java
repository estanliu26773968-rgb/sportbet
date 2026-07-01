package com.sportbet.slot.reel.engine.model;

import com.sportbet.slot.reel.domain.enums.SlotSymbolType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SymbolDef {

    private String symbolCode;
    private SlotSymbolType symbolType;
    private int weight;
    private BigDecimal payoutX3;
    private BigDecimal payoutX4;
    private BigDecimal payoutX5;

    public BigDecimal payoutForCount(int count) {
        return switch (count) {
            case 3 -> payoutX3;
            case 4 -> payoutX4;
            case 5 -> payoutX5;
            default -> BigDecimal.ZERO;
        };
    }
}
