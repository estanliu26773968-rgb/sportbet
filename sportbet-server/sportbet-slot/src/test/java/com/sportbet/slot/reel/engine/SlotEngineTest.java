package com.sportbet.slot.reel.engine;

import com.sportbet.slot.reel.domain.enums.SlotSymbolType;
import com.sportbet.slot.reel.engine.model.PaylineDef;
import com.sportbet.slot.reel.engine.model.PayoutResult;
import com.sportbet.slot.reel.engine.model.ReelGrid;
import com.sportbet.slot.reel.engine.model.SymbolDef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SlotEngineTest {

    private SlotRandomEngine randomEngine;
    private SlotPayoutEngine payoutEngine;
    private List<SymbolDef> symbols;
    private List<PaylineDef> paylines;

    @BeforeEach
    void setUp() {
        SymbolWeightEngine weightEngine = new SymbolWeightEngine();
        randomEngine = new SlotRandomEngine(weightEngine);
        PaylineEngine paylineEngine = new PaylineEngine();
        payoutEngine = new SlotPayoutEngine(paylineEngine);
        symbols = List.of(
                SymbolDef.builder().symbolCode("CHERRY").symbolType(SlotSymbolType.NORMAL)
                        .weight(30).payoutX3(new BigDecimal("2")).payoutX4(BigDecimal.ZERO).payoutX5(BigDecimal.ZERO).build(),
                SymbolDef.builder().symbolCode("WILD").symbolType(SlotSymbolType.WILD)
                        .weight(1).payoutX3(BigDecimal.ZERO).payoutX4(BigDecimal.ZERO).payoutX5(BigDecimal.ZERO).build(),
                SymbolDef.builder().symbolCode("SCATTER").symbolType(SlotSymbolType.SCATTER)
                        .weight(1).payoutX3(BigDecimal.ZERO).payoutX4(BigDecimal.ZERO).payoutX5(BigDecimal.ZERO).build()
        );
        paylines = List.of(
                PaylineDef.builder().lineIndex(1).positions(new int[]{1, 1, 1}).build(),
                PaylineDef.builder().lineIndex(2).positions(new int[]{0, 0, 0}).build()
        );
    }

    @Test
    void debugSeedShouldBeReproducible() {
        ReelGrid first = randomEngine.spin(3, 3, symbols, 42L);
        ReelGrid second = randomEngine.spin(3, 3, symbols, 42L);
        assertEquals(first.toView(), second.toView());
    }

    @Test
    void payoutUsesBetTimesMultiplier() {
        ReelGrid grid = new ReelGrid(3, 3);
        grid.set(0, 1, "CHERRY");
        grid.set(1, 1, "CHERRY");
        grid.set(2, 1, "CHERRY");

        PayoutResult payout = payoutEngine.calculate(new BigDecimal("10"), grid, paylines, symbols);
        assertNotNull(payout);
        assertEquals(new BigDecimal("20.0000"), payout.getWinAmount());
        assertEquals(new BigDecimal("2"), payout.getTotalMultiplier());
    }
}
