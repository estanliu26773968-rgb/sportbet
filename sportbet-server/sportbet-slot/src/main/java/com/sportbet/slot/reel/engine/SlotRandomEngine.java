package com.sportbet.slot.reel.engine;

import com.sportbet.slot.reel.engine.model.ReelGrid;
import com.sportbet.slot.reel.engine.model.SymbolDef;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;
import java.util.Random;

@Component
public class SlotRandomEngine {

    private final SymbolWeightEngine symbolWeightEngine;
    private final SecureRandom secureRandom = new SecureRandom();

    public SlotRandomEngine(SymbolWeightEngine symbolWeightEngine) {
        this.symbolWeightEngine = symbolWeightEngine;
    }

    public ReelGrid spin(int reelCount, int rowCount, List<SymbolDef> symbols) {
        return spin(reelCount, rowCount, symbols, null);
    }

    public ReelGrid spin(int reelCount, int rowCount, List<SymbolDef> symbols, Long debugSeed) {
        Random random = debugSeed != null ? new Random(debugSeed) : secureRandom;
        ReelGrid grid = new ReelGrid(reelCount, rowCount);
        for (int reel = 0; reel < reelCount; reel++) {
            for (int row = 0; row < rowCount; row++) {
                grid.set(reel, row, symbolWeightEngine.pickSymbol(symbols, random));
            }
        }
        return grid;
    }
}
