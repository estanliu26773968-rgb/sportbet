package com.sportbet.casino.dragontiger.engine;

import com.sportbet.casino.dragontiger.domain.enums.DtBetType;
import com.sportbet.casino.dragontiger.domain.enums.DtSettleStatus;
import com.sportbet.casino.dragontiger.domain.enums.DtWinner;
import com.sportbet.casino.dragontiger.engine.model.DealOutcome;
import com.sportbet.casino.dragontiger.engine.model.DtBetLine;
import com.sportbet.casino.dragontiger.engine.model.DtPayoutResult;
import com.sportbet.casino.dragontiger.properties.DragonTigerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DragonTigerEngineTest {

    private DragonTigerDealEngine dealEngine;
    private DragonTigerPayoutEngine payoutEngine;
    private DragonTigerBetValidator betValidator;

    @BeforeEach
    void setUp() {
        DragonTigerProperties properties = new DragonTigerProperties();
        properties.setDebugMode(true);
        properties.setDeckCount(8);
        dealEngine = new DragonTigerDealEngine(properties);
        payoutEngine = new DragonTigerPayoutEngine();
        betValidator = new DragonTigerBetValidator(properties);
    }

    @Test
    void DT_E01_debugSeedShouldBeReproducible() {
        DealOutcome first = dealEngine.deal(100L);
        DealOutcome second = dealEngine.deal(100L);
        assertEquals(first.getDragonCard(), second.getDragonCard());
        assertEquals(first.getTigerCard(), second.getTigerCard());
        assertEquals(first.getWinner(), second.getWinner());
    }

    @Test
    void DT_E02_dragonBetWinsWhenDragonHigher() {
        DealOutcome outcome = dealEngine.describe("KS", "2H");
        assertEquals(DtWinner.DRAGON, outcome.getWinner());
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.DRAGON).amount(new BigDecimal("100")).build()
        ), outcome);
        assertEquals(new BigDecimal("200.0000"), result.getTotalPayout());
        assertEquals(DtSettleStatus.WIN, result.getSettleStatus());
        assertTrue(result.getLineResults().get(0).isHit());
    }

    @Test
    void DT_E03_tigerBetWinsWhenTigerHigher() {
        DealOutcome outcome = dealEngine.describe("3C", "QH");
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.TIGER).amount(new BigDecimal("50")).build()
        ), outcome);
        assertEquals(new BigDecimal("100.0000"), result.getTotalPayout());
    }

    @Test
    void DT_E04_tieBetPaysEightToOne() {
        DealOutcome outcome = dealEngine.describe("7D", "7S");
        assertEquals(DtWinner.TIE, outcome.getWinner());
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.TIE).amount(new BigDecimal("10")).build()
        ), outcome);
        assertEquals(new BigDecimal("90.0000"), result.getTotalPayout());
    }

    @Test
    void DT_E05_dragonBetLosesOnTie() {
        DealOutcome outcome = dealEngine.describe("9H", "9C");
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.DRAGON).amount(new BigDecimal("100")).build()
        ), outcome);
        assertEquals(BigDecimal.ZERO.setScale(4), result.getTotalPayout());
        assertEquals(DtSettleStatus.LOSE, result.getSettleStatus());
        assertFalse(result.getLineResults().get(0).isHit());
    }

    @Test
    void DT_E06_dragonOddSideBet() {
        DealOutcome outcome = dealEngine.describe("5H", "2C");
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.DRAGON_ODD).amount(new BigDecimal("20")).build()
        ), outcome);
        assertEquals(new BigDecimal("40.0000"), result.getTotalPayout());
    }

    @Test
    void DT_E07_redSideBetOnDragonCard() {
        DealOutcome outcome = dealEngine.describe("AD", "KC");
        assertTrue(outcome.isDragonRed());
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.RED).amount(new BigDecimal("30")).build()
        ), outcome);
        assertEquals(new BigDecimal("60.0000"), result.getTotalPayout());
    }

    @Test
    void DT_E08_blackSideBetOnDragonCard() {
        DealOutcome outcome = dealEngine.describe("JS", "AH");
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.BLACK).amount(new BigDecimal("25")).build()
        ), outcome);
        assertEquals(new BigDecimal("50.0000"), result.getTotalPayout());
    }

    @Test
    void DT_E09_betValidatorRejectsZeroAmount() {
        try {
            betValidator.validateLine(DtBetLine.builder()
                    .betType(DtBetType.DRAGON)
                    .amount(BigDecimal.ZERO)
                    .build());
            throw new AssertionError("expected exception");
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("大于0"));
        }
    }

    @Test
    void DT_E10_multiBetCombinedPayout() {
        DealOutcome outcome = dealEngine.describe("KH", "3D");
        DtPayoutResult result = payoutEngine.calculate(List.of(
                DtBetLine.builder().betType(DtBetType.DRAGON).amount(new BigDecimal("100")).build(),
                DtBetLine.builder().betType(DtBetType.TIGER_ODD).amount(new BigDecimal("50")).build()
        ), outcome);
        assertEquals(new BigDecimal("300.0000"), result.getTotalPayout());
        assertEquals(DtSettleStatus.WIN, result.getSettleStatus());
    }
}
