package com.sportbet.casino.blackjack.engine;

import com.sportbet.casino.blackjack.domain.enums.BjHandOutcome;
import com.sportbet.casino.blackjack.domain.enums.BjSettleStatus;
import com.sportbet.casino.blackjack.engine.model.GameRound;
import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.casino.blackjack.engine.model.SettlementResult;
import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlackjackEngineTest {

    private BlackjackRulesEngine rulesEngine;
    private BlackjackSettlementEngine settlementEngine;
    private BlackjackBetValidator betValidator;
    private BlackjackProperties properties;

    @BeforeEach
    void setUp() {
        properties = new BlackjackProperties();
        properties.setDeckCount(6);
        properties.setDebugMode(true);
        rulesEngine = new BlackjackRulesEngine();
        settlementEngine = new BlackjackSettlementEngine(properties);
        betValidator = new BlackjackBetValidator(properties);
    }

    @Test
    void BJ_R01_debugSeedShouldBeReproducible() {
        BlackjackDeckEngine first = BlackjackDeckEngine.create(6, 42L);
        BlackjackDeckEngine second = BlackjackDeckEngine.create(6, 42L);
        List<String> preview1 = first.previewDealOrder(8);
        List<String> preview2 = second.previewDealOrder(8);
        assertEquals(preview1, preview2);

        GameRound round1 = rulesEngine.dealInitial(first);
        GameRound round2 = rulesEngine.dealInitial(second);
        assertEquals(round1.getPlayerHand().cardCodes(), round2.getPlayerHand().cardCodes());
        assertEquals(round1.getDealerHand().cardCodes(), round2.getDealerHand().cardCodes());
    }

    @Test
    void BJ_R02_playerBustShouldLose() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("TS", "9S", "9H", "8D", "KC"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.hit(round.getPlayerHand(), deck);
        assertTrue(rulesEngine.isBust(round.getPlayerHand()));

        SettlementResult result = settlementEngine.settle(
                new BigDecimal("100"), round.getPlayerHand(), BjHandOutcome.LOSE);
        assertEquals(BjSettleStatus.LOSE, result.getSettleStatus());
        assertEquals(new BigDecimal("0.0000"), result.getPayoutAmount());
    }

    @Test
    void BJ_R03_playerBlackjackShouldWinAtThreeToTwo() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("AH", "9S", "KH", "8D"));
        GameRound round = rulesEngine.dealInitial(deck);
        assertTrue(rulesEngine.isBlackjack(round.getPlayerHand()));
        assertFalse(rulesEngine.isBlackjack(round.getDealerHand()));

        BjHandOutcome outcome = rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand());
        assertEquals(BjHandOutcome.BLACKJACK, outcome);

        SettlementResult result = settlementEngine.settle(
                new BigDecimal("100"), round.getPlayerHand(), outcome);
        assertEquals(new BigDecimal("250.0000"), result.getPayoutAmount());
        assertEquals(new BigDecimal("2.5"), result.getTotalMultiplier());
    }

    @Test
    void BJ_R04_bothBlackjackShouldPush() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("AH", "AS", "KH", "KD"));
        GameRound round = rulesEngine.dealInitial(deck);
        BjHandOutcome outcome = rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand());
        assertEquals(BjHandOutcome.PUSH, outcome);

        SettlementResult result = settlementEngine.settle(
                new BigDecimal("100"), round.getPlayerHand(), outcome);
        assertEquals(new BigDecimal("100.0000"), result.getPayoutAmount());
    }

    @Test
    void BJ_R05_dealerBustPlayerWins() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("TS", "TH", "QH", "6D", "TC"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.stand(round.getPlayerHand());
        rulesEngine.playDealer(round.getDealerHand(), deck);

        assertTrue(rulesEngine.isBust(round.getDealerHand()));
        BjHandOutcome outcome = rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand());
        assertEquals(BjHandOutcome.WIN, outcome);
    }

    @Test
    void BJ_R06_playerTwentyBeatsDealerNineteen() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("TS", "9H", "QH", "TS", "9D"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.stand(round.getPlayerHand());
        rulesEngine.playDealer(round.getDealerHand(), deck);

        assertEquals(20, rulesEngine.handValue(round.getPlayerHand()));
        assertEquals(19, rulesEngine.handValue(round.getDealerHand()));
        assertEquals(BjHandOutcome.WIN, rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand()));
    }

    @Test
    void BJ_R07_playerEighteenLosesToDealerTwenty() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("9H", "TH", "9D", "KD"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.stand(round.getPlayerHand());
        rulesEngine.playDealer(round.getDealerHand(), deck);

        assertEquals(BjHandOutcome.LOSE, rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand()));
    }

    @Test
    void BJ_R08_pushOnEqualNineteen() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("TS", "9D", "9H", "TS"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.stand(round.getPlayerHand());
        rulesEngine.playDealer(round.getDealerHand(), deck);

        assertEquals(BjHandOutcome.PUSH, rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand()));
    }

    @Test
    void BJ_R09_doubleWinPaysDoubleStake() {
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(
                Arrays.asList("5H", "9H", "6D", "9D", "TH"));
        GameRound round = rulesEngine.dealInitial(deck);
        rulesEngine.doubleDown(round.getPlayerHand(), deck);
        rulesEngine.playDealer(round.getDealerHand(), deck);

        BjHandOutcome outcome = rulesEngine.resolveOutcome(
                round.getPlayerHand(), round.getDealerHand());
        assertEquals(BjHandOutcome.WIN, outcome);

        SettlementResult result = settlementEngine.settle(
                new BigDecimal("100"), round.getPlayerHand(), outcome);
        assertEquals(new BigDecimal("400.0000"), result.getPayoutAmount());
        assertEquals(new BigDecimal("200.0000"), result.getEffectiveBet());
    }

    @Test
    void BJ_R10_dealerSixteenMustHit() {
        HandState dealer = HandState.builder().build();
        dealer.getCards().add(BlackjackDeckEngine.parseCard("TH"));
        dealer.getCards().add(BlackjackDeckEngine.parseCard("6D"));
        BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(List.of("5H"));

        assertEquals(16, rulesEngine.handValue(dealer));
        rulesEngine.playDealer(dealer, deck);
        assertEquals(21, rulesEngine.handValue(dealer));
        assertTrue(dealer.isStood());
    }

    @Test
    void betValidatorRejectsOutOfRange() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> betValidator.validateBetAmount(new BigDecimal("1")));
    }
}
