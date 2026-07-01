package com.sportbet.sportsbook.parlay.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParlayOddsEngineTest {

    @Test
    void calculateTotalOdds_multipliesLegOdds() {
        BigDecimal total = ParlayOddsEngine.calculateTotalOdds(List.of(
                new BigDecimal("2.00"),
                new BigDecimal("1.50")
        ));
        assertEquals(0, total.compareTo(new BigDecimal("3.0000")));
    }

    @Test
    void calculatePotentialWin_usesStakeAndTotalOdds() {
        BigDecimal win = ParlayOddsEngine.calculatePotentialWin(
                new BigDecimal("100"),
                List.of(new BigDecimal("2.00"), new BigDecimal("1.50")));
        assertEquals(0, win.compareTo(new BigDecimal("300.0000")));
    }
}
