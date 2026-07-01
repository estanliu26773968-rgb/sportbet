package com.sportbet.casino.roulette.engine;

import com.sportbet.casino.roulette.domain.enums.RlBetType;
import com.sportbet.casino.roulette.domain.enums.RlSettleStatus;
import com.sportbet.casino.roulette.engine.model.RlBetLine;
import com.sportbet.casino.roulette.engine.model.RlPayoutResult;
import com.sportbet.casino.roulette.engine.model.SpinOutcome;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouletteEngineTest {

    private RouletteRngEngine rngEngine;
    private RoulettePayoutEngine payoutEngine;
    private RouletteBetValidator betValidator;
    private RouletteProperties properties;

    @BeforeEach
    void setUp() {
        properties = new RouletteProperties();
        properties.setDebugMode(true);
        rngEngine = new RouletteRngEngine();
        payoutEngine = new RoulettePayoutEngine();
        betValidator = new RouletteBetValidator(properties);
    }

    @Test
    void RL_R01_debugSeedShouldBeReproducible() {
        SpinOutcome first = rngEngine.spin(100L);
        SpinOutcome second = rngEngine.spin(100L);
        assertEquals(first.getNumber(), second.getNumber());
        assertEquals(first.getColor(), second.getColor());
    }

    @Test
    void RL_R02_straightHitPaysThirtyFiveToOne() {
        SpinOutcome outcome = rngEngine.describe(17);
        RlPayoutResult result = payoutEngine.calculate(List.of(
                RlBetLine.builder()
                        .betType(RlBetType.STRAIGHT)
                        .betNumber(17)
                        .amount(new BigDecimal("10"))
                        .build()
        ), outcome);

        assertEquals(new BigDecimal("360.0000"), result.getTotalPayout());
        assertEquals(RlSettleStatus.WIN, result.getSettleStatus());
        assertTrue(result.getLineResults().get(0).isHit());
    }

    @Test
    void RL_R03_redBetWinsEvenMoney() {
        SpinOutcome outcome = rngEngine.describe(1);
        RlPayoutResult result = payoutEngine.calculate(List.of(
                RlBetLine.builder()
                        .betType(RlBetType.RED)
                        .amount(new BigDecimal("50"))
                        .build()
        ), outcome);

        assertEquals("RED", outcome.getColor());
        assertEquals(new BigDecimal("100.0000"), result.getTotalPayout());
    }

    @Test
    void RL_R04_redBetLosesOnZero() {
        SpinOutcome outcome = rngEngine.describe(0);
        RlPayoutResult result = payoutEngine.calculate(List.of(
                RlBetLine.builder()
                        .betType(RlBetType.RED)
                        .amount(new BigDecimal("50"))
                        .build()
        ), outcome);

        assertEquals(RlSettleStatus.LOSE, result.getSettleStatus());
        assertEquals(new BigDecimal("0.0000"), result.getTotalPayout());
        assertFalse(result.getLineResults().get(0).isHit());
    }

    @Test
    void RL_R05_dozenBetWinsTwoToOne() {
        SpinOutcome outcome = rngEngine.describe(5);
        RlPayoutResult result = payoutEngine.calculate(List.of(
                RlBetLine.builder()
                        .betType(RlBetType.DOZEN_1)
                        .amount(new BigDecimal("10"))
                        .build()
        ), outcome);

        assertEquals("DOZEN_1", outcome.getDozen());
        assertEquals(new BigDecimal("30.0000"), result.getTotalPayout());
    }

    @Test
    void RL_R06_zeroInvalidatesOutsideBets() {
        SpinOutcome outcome = rngEngine.describe(0);
        RlPayoutResult result = payoutEngine.calculate(Arrays.asList(
                RlBetLine.builder().betType(RlBetType.RED).amount(new BigDecimal("10")).build(),
                RlBetLine.builder().betType(RlBetType.BLACK).amount(new BigDecimal("10")).build(),
                RlBetLine.builder().betType(RlBetType.ODD).amount(new BigDecimal("10")).build(),
                RlBetLine.builder().betType(RlBetType.EVEN).amount(new BigDecimal("10")).build(),
                RlBetLine.builder().betType(RlBetType.DOZEN_1).amount(new BigDecimal("10")).build()
        ), outcome);

        assertEquals(new BigDecimal("0.0000"), result.getTotalPayout());
        result.getLineResults().forEach(line -> assertFalse(line.isHit()));
    }

    @Test
    void RL_R07_multiBetPayoutIsSumOfLines() {
        SpinOutcome outcome = rngEngine.describe(17);
        RlPayoutResult result = payoutEngine.calculate(Arrays.asList(
                RlBetLine.builder().betType(RlBetType.RED).amount(new BigDecimal("50")).build(),
                RlBetLine.builder()
                        .betType(RlBetType.STRAIGHT)
                        .betNumber(17)
                        .amount(new BigDecimal("10"))
                        .build()
        ), outcome);

        assertEquals(new BigDecimal("60.0000"), result.getTotalBet());
        assertEquals(new BigDecimal("360.0000"), result.getTotalPayout());
        assertFalse(result.getLineResults().get(0).isHit());
        assertTrue(result.getLineResults().get(1).isHit());
    }

    @Test
    void betValidatorRejectsInvalidStraight() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> betValidator.validateLine(RlBetLine.builder()
                        .betType(RlBetType.STRAIGHT)
                        .betNumber(37)
                        .amount(new BigDecimal("10"))
                        .build()));
    }
}
