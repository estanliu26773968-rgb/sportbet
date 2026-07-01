package com.sportbet.slot.reel.engine;

import com.sportbet.slot.reel.domain.enums.SlotSymbolType;
import com.sportbet.slot.reel.engine.model.PaylineDef;
import com.sportbet.slot.reel.engine.model.PaylineHit;
import com.sportbet.slot.reel.engine.model.ReelGrid;
import com.sportbet.slot.reel.engine.model.SymbolDef;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PaylineEngine {

    public List<PaylineHit> evaluate(ReelGrid grid, List<PaylineDef> paylines, Map<String, SymbolDef> symbolMap) {
        List<PaylineHit> hits = new ArrayList<>();
        for (PaylineDef payline : paylines) {
            PaylineHit hit = evaluateLine(grid, payline.getPositions(), payline.getLineIndex(), symbolMap);
            if (hit != null) {
                hits.add(hit);
            }
        }
        return hits;
    }

    public int countSymbol(ReelGrid grid, SlotSymbolType type, Map<String, SymbolDef> symbolMap) {
        int count = 0;
        for (int reel = 0; reel < grid.getReelCount(); reel++) {
            for (int row = 0; row < grid.getRowCount(); row++) {
                SymbolDef def = symbolMap.get(grid.get(reel, row));
                if (def != null && def.getSymbolType() == type) {
                    count++;
                }
            }
        }
        return count;
    }

    private PaylineHit evaluateLine(ReelGrid grid, int[] positions, int lineIndex, Map<String, SymbolDef> symbolMap) {
        if (positions.length == 0) {
            return null;
        }
        String anchor = resolveAnchor(grid, positions[0], symbolMap);
        if (anchor == null) {
            return null;
        }
        int matchCount = 1;
        for (int reel = 1; reel < positions.length; reel++) {
            String current = grid.get(reel, positions[reel]);
            SymbolDef def = symbolMap.get(current);
            if (def == null) {
                break;
            }
            if (def.getSymbolType() == SlotSymbolType.SCATTER) {
                break;
            }
            if (current.equals(anchor) || def.getSymbolType() == SlotSymbolType.WILD) {
                matchCount++;
            } else {
                break;
            }
        }
        if (matchCount < 3) {
            return null;
        }
        SymbolDef anchorDef = symbolMap.get(anchor);
        BigDecimal multiplier = anchorDef == null ? BigDecimal.ZERO : anchorDef.payoutForCount(matchCount);
        if (multiplier.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return PaylineHit.builder()
                .paylineIndex(lineIndex)
                .symbolCode(anchor)
                .matchCount(matchCount)
                .multiplier(multiplier)
                .build();
    }

    private String resolveAnchor(ReelGrid grid, int row, Map<String, SymbolDef> symbolMap) {
        String symbol = grid.get(0, row);
        SymbolDef def = symbolMap.get(symbol);
        if (def == null || def.getSymbolType() == SlotSymbolType.SCATTER) {
            return null;
        }
        if (def.getSymbolType() == SlotSymbolType.WILD) {
            for (int reel = 1; reel < grid.getReelCount(); reel++) {
                for (int r = 0; r < grid.getRowCount(); r++) {
                    SymbolDef candidate = symbolMap.get(grid.get(reel, r));
                    if (candidate != null && candidate.getSymbolType() == SlotSymbolType.NORMAL) {
                        return candidate.getSymbolCode();
                    }
                }
            }
            return null;
        }
        return symbol;
    }

    public Map<String, SymbolDef> toSymbolMap(List<SymbolDef> symbols) {
        return symbols.stream().collect(Collectors.toMap(SymbolDef::getSymbolCode, s -> s, (a, b) -> a));
    }
}
