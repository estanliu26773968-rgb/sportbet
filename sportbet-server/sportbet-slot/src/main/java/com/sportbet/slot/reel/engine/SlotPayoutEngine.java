package com.sportbet.slot.reel.engine;

import com.sportbet.slot.reel.domain.enums.SlotSymbolType;
import com.sportbet.slot.reel.engine.model.PaylineDef;
import com.sportbet.slot.reel.engine.model.PaylineHit;
import com.sportbet.slot.reel.engine.model.PayoutResult;
import com.sportbet.slot.reel.engine.model.ReelGrid;
import com.sportbet.slot.reel.engine.model.SymbolDef;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class SlotPayoutEngine {

    private static final BigDecimal SCATTER_BONUS_X3 = new BigDecimal("5");
    private static final BigDecimal SCATTER_BONUS_X4 = new BigDecimal("10");
    private static final BigDecimal SCATTER_BONUS_X5 = new BigDecimal("20");

    private final PaylineEngine paylineEngine;

    public SlotPayoutEngine(PaylineEngine paylineEngine) {
        this.paylineEngine = paylineEngine;
    }

    public PayoutResult calculate(BigDecimal betAmount, ReelGrid grid, List<PaylineDef> paylines,
                                  List<SymbolDef> symbols) {
        Map<String, SymbolDef> symbolMap = paylineEngine.toSymbolMap(symbols);
        List<PaylineHit> hits = paylineEngine.evaluate(grid, paylines, symbolMap);

        BigDecimal totalMultiplier = BigDecimal.ZERO;
        for (PaylineHit hit : hits) {
            totalMultiplier = totalMultiplier.add(hit.getMultiplier());
        }

        int scatterCount = paylineEngine.countSymbol(grid, SlotSymbolType.SCATTER, symbolMap);
        int wildCount = paylineEngine.countSymbol(grid, SlotSymbolType.WILD, symbolMap);
        if (scatterCount >= 3) {
            BigDecimal scatterBonus = switch (scatterCount) {
                case 3 -> SCATTER_BONUS_X3;
                case 4 -> SCATTER_BONUS_X4;
                default -> SCATTER_BONUS_X5;
            };
            totalMultiplier = totalMultiplier.add(scatterBonus);
            hits.add(PaylineHit.builder()
                    .paylineIndex(-1)
                    .symbolCode("SCATTER")
                    .matchCount(scatterCount)
                    .multiplier(scatterBonus)
                    .build());
        }

        BigDecimal winAmount = betAmount.multiply(totalMultiplier).setScale(4, RoundingMode.HALF_UP);
        return PayoutResult.builder()
                .totalMultiplier(totalMultiplier)
                .winAmount(winAmount)
                .paylineHits(hits)
                .scatterCount(scatterCount)
                .wildCount(wildCount)
                .build();
    }
}
