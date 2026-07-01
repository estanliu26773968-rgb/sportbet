package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParlaySettlementAggregatorTest {

    @Test
    void allWin_returnsWin() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.WIN.getCode(),
                ParlayItemResult.WIN.getCode()));
        assertEquals(ParlaySettleStatus.WIN, status);
    }

    @Test
    void anyLose_returnsLose() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.WIN.getCode(),
                ParlayItemResult.LOSE.getCode()));
        assertEquals(ParlaySettleStatus.LOSE, status);
    }

    @Test
    void anyVoid_returnsVoid() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.WIN.getCode(),
                ParlayItemResult.VOID.getCode()));
        assertEquals(ParlaySettleStatus.VOID, status);
    }

    @Test
    void halfLoseLeg_returnsLose() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.WIN.getCode(),
                ParlayItemResult.HALF_LOSE.getCode()));
        assertEquals(ParlaySettleStatus.LOSE, status);
    }

    @Test
    void winAndHalfWin_returnsHalfWin() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.WIN.getCode(),
                ParlayItemResult.HALF_WIN.getCode()));
        assertEquals(ParlaySettleStatus.HALF_WIN, status);
    }

    @Test
    void allVoid_returnsVoid() {
        ParlaySettleStatus status = ParlaySettlementAggregator.aggregate(List.of(
                ParlayItemResult.VOID.getCode(),
                ParlayItemResult.VOID.getCode()));
        assertEquals(ParlaySettleStatus.VOID, status);
    }

    @Test
    void pendingLeg_throws() {
        List<String> pending = new ArrayList<>();
        pending.add(ParlayItemResult.WIN.getCode());
        pending.add(null);
        assertThrows(IllegalStateException.class, () -> ParlaySettlementAggregator.aggregate(pending));
    }
}
