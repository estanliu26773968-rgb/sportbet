package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParlaySettlementCalculatorTest {

    @Test
    void halfWinEffectiveOdds_usesAsianFormula() {
        BigDecimal effective = ParlaySettlementCalculator.halfWinEffectiveOdds(new BigDecimal("2.00"));
        assertEquals(0, effective.compareTo(new BigDecimal("1.5000")));
    }

    @Test
    void calculatePayout_allWin() {
        List<ParlayItem> items = List.of(
                leg("WIN", "2.00"),
                leg("WIN", "1.50"));
        BigDecimal payout = ParlaySettlementCalculator.calculatePayout(
                new BigDecimal("100"), items, ParlaySettleStatus.WIN);
        assertEquals(0, payout.compareTo(new BigDecimal("300.0000")));
    }

    @Test
    void calculatePayout_voidRefund() {
        List<ParlayItem> items = List.of(
                leg("VOID", "2.00"),
                leg("VOID", "1.50"));
        BigDecimal payout = ParlaySettlementCalculator.calculatePayout(
                new BigDecimal("100"), items, ParlaySettleStatus.VOID);
        assertEquals(0, payout.compareTo(new BigDecimal("100.0000")));
    }

    @Test
    void calculatePayout_loseZero() {
        List<ParlayItem> items = List.of(
                leg("WIN", "2.00"),
                leg("LOSE", "1.50"));
        BigDecimal payout = ParlaySettlementCalculator.calculatePayout(
                new BigDecimal("100"), items, ParlaySettleStatus.LOSE);
        assertEquals(0, payout.compareTo(new BigDecimal("0.0000")));
    }

    @Test
    void calculatePayout_halfWinWithAdjustedOdds() {
        List<ParlayItem> items = List.of(
                leg("WIN", "2.00"),
                leg("HALF_WIN", "2.00"));
        BigDecimal payout = ParlaySettlementCalculator.calculatePayout(
                new BigDecimal("100"), items, ParlaySettleStatus.HALF_WIN);
        assertEquals(0, payout.compareTo(new BigDecimal("300.0000")));
    }

    private ParlayItem leg(String result, String odds) {
        ParlayItem item = new ParlayItem();
        item.setResult(result);
        item.setOddsValue(new BigDecimal(odds));
        return item;
    }
}
