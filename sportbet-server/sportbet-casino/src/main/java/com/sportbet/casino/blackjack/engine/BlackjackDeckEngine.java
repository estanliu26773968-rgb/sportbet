package com.sportbet.casino.blackjack.engine;

import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.casino.blackjack.engine.model.PlayingCard;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BlackjackDeckEngine {

    private static final String[] SUITS = {"S", "H", "D", "C"};
    private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "T", "J", "Q", "K"};
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final List<PlayingCard> shoe;
    private final Random random;

    private BlackjackDeckEngine(List<PlayingCard> shoe, Random random) {
        this.shoe = shoe;
        this.random = random;
    }

    public static BlackjackDeckEngine create(int deckCount) {
        return create(deckCount, null);
    }

    public static BlackjackDeckEngine create(int deckCount, Long debugSeed) {
        List<PlayingCard> cards = buildShoe(deckCount);
        Random random = debugSeed != null ? new Random(debugSeed) : SECURE_RANDOM;
        Collections.shuffle(cards, random);
        return new BlackjackDeckEngine(cards, random);
    }

    /** 测试专用：按给定牌序构造牌靴（后抽为先发） */
    public static BlackjackDeckEngine fromCardCodes(List<String> cardCodes) {
        List<PlayingCard> cards = new ArrayList<>();
        for (int i = cardCodes.size() - 1; i >= 0; i--) {
            cards.add(parseCard(cardCodes.get(i)));
        }
        return new BlackjackDeckEngine(cards, new Random(0));
    }

    public static List<PlayingCard> buildShoe(int deckCount) {
        List<PlayingCard> cards = new ArrayList<>();
        for (int d = 0; d < deckCount; d++) {
            for (String suit : SUITS) {
                for (String rank : RANKS) {
                    cards.add(PlayingCard.builder().rank(rank).suit(suit).build());
                }
            }
        }
        return cards;
    }

    public PlayingCard draw() {
        if (shoe.isEmpty()) {
            throw new IllegalStateException("Shoe exhausted");
        }
        return shoe.remove(shoe.size() - 1);
    }

    public int remainingCards() {
        return shoe.size();
    }

    public List<String> previewDealOrder(int count) {
        List<String> preview = new ArrayList<>();
        for (int i = shoe.size() - count; i < shoe.size(); i++) {
            if (i >= 0) {
                preview.add(shoe.get(i).code());
            }
        }
        Collections.reverse(preview);
        return preview;
    }

    public static PlayingCard parseCard(String code) {
        if (code == null || code.length() < 2) {
            throw new IllegalArgumentException("Invalid card code: " + code);
        }
        return PlayingCard.builder()
                .rank(code.substring(0, code.length() - 1))
                .suit(code.substring(code.length() - 1))
                .build();
    }

    public void dealTo(HandState hand) {
        hand.getCards().add(draw());
    }

    public List<String> exportRemainingCards() {
        List<String> remaining = new ArrayList<>();
        for (int i = shoe.size() - 1; i >= 0; i--) {
            remaining.add(shoe.get(i).code());
        }
        return remaining;
    }
}
