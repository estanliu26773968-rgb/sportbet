package com.sportbet.casino.blackjack.engine;

import com.sportbet.casino.blackjack.domain.enums.BjHandOutcome;
import com.sportbet.casino.blackjack.engine.model.GameRound;
import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.casino.blackjack.engine.model.PlayingCard;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BlackjackRulesEngine {

    public GameRound dealInitial(BlackjackDeckEngine deck) {
        HandState player = HandState.builder().build();
        HandState dealer = HandState.builder().build();
        deck.dealTo(player);
        deck.dealTo(dealer);
        deck.dealTo(player);
        deck.dealTo(dealer);
        return GameRound.builder()
                .playerHand(player)
                .dealerHand(dealer)
                .dealerHoleRevealed(false)
                .build();
    }

    public void hit(HandState hand, BlackjackDeckEngine deck) {
        if (hand.isStood() || isBust(hand)) {
            throw new IllegalStateException("Cannot hit on stood or bust hand");
        }
        deck.dealTo(hand);
    }

    public void stand(HandState hand) {
        hand.setStood(true);
    }

    public void doubleDown(HandState hand, BlackjackDeckEngine deck) {
        if (hand.getCards().size() != 2 || hand.isDoubled()) {
            throw new IllegalStateException("Double only allowed on initial two cards");
        }
        hand.setDoubled(true);
        hit(hand, deck);
        hand.setStood(true);
    }

    public void playDealer(HandState dealerHand, BlackjackDeckEngine deck) {
        while (handValue(dealerHand) < 17) {
            hit(dealerHand, deck);
        }
        dealerHand.setStood(true);
    }

    public BjHandOutcome resolveOutcome(HandState player, HandState dealer) {
        boolean playerBj = isBlackjack(player);
        boolean dealerBj = isBlackjack(dealer);

        if (playerBj && dealerBj) {
            return BjHandOutcome.PUSH;
        }
        if (playerBj) {
            return BjHandOutcome.BLACKJACK;
        }
        if (isBust(player)) {
            return BjHandOutcome.LOSE;
        }
        if (dealerBj) {
            return BjHandOutcome.LOSE;
        }
        if (isBust(dealer)) {
            return BjHandOutcome.WIN;
        }

        int playerValue = handValue(player);
        int dealerValue = handValue(dealer);
        if (playerValue > dealerValue) {
            return BjHandOutcome.WIN;
        }
        if (playerValue < dealerValue) {
            return BjHandOutcome.LOSE;
        }
        return BjHandOutcome.PUSH;
    }

    public int handValue(HandState hand) {
        int total = 0;
        int aces = 0;
        for (PlayingCard card : hand.getCards()) {
            int point = card.pointValue();
            total += point;
            if ("A".equals(card.getRank())) {
                aces++;
            }
        }
        while (total > 21 && aces > 0) {
            total -= 10;
            aces--;
        }
        return total;
    }

    public boolean isBust(HandState hand) {
        return handValue(hand) > 21;
    }

    public boolean isBlackjack(HandState hand) {
        return hand.getCards().size() == 2 && handValue(hand) == 21;
    }

    public boolean canHit(HandState hand) {
        return !hand.isStood() && !isBust(hand);
    }

    public boolean canStand(HandState hand) {
        return !hand.isStood() && !isBust(hand);
    }

    public boolean canDouble(HandState hand) {
        return hand.getCards().size() == 2 && !hand.isDoubled() && !hand.isStood() && !isBust(hand);
    }

    public String dealerUpCard(HandState dealerHand) {
        List<PlayingCard> cards = dealerHand.getCards();
        if (cards.isEmpty()) {
            return null;
        }
        return cards.get(0).code();
    }
}
