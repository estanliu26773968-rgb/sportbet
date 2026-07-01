package com.sportbet.slot.reel.engine;

import com.sportbet.slot.reel.engine.model.SymbolDef;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class SymbolWeightEngine {

    public String pickSymbol(List<SymbolDef> symbols, Random random) {
        int totalWeight = symbols.stream().mapToInt(SymbolDef::getWeight).sum();
        if (totalWeight <= 0) {
            return symbols.get(0).getSymbolCode();
        }
        int roll = random.nextInt(totalWeight);
        int cursor = 0;
        for (SymbolDef symbol : symbols) {
            cursor += symbol.getWeight();
            if (roll < cursor) {
                return symbol.getSymbolCode();
            }
        }
        return symbols.get(symbols.size() - 1).getSymbolCode();
    }
}
