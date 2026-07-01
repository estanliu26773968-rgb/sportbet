package com.sportbet.casino.dragontiger.engine;

import com.sportbet.casino.dragontiger.domain.enums.DtWinner;
import com.sportbet.casino.dragontiger.engine.model.DealOutcome;
import com.sportbet.casino.dragontiger.engine.model.PlayingCard;
import com.sportbet.casino.dragontiger.properties.DragonTigerProperties;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Component
public class DragonTigerDealEngine {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final char[] RANKS = {'A', '2', '3', '4', '5', '6', '7', '8', '9', 'T', 'J', 'Q', 'K'};
    private static final char[] SUITS = {'S', 'H', 'D', 'C'};

    private final DragonTigerProperties properties;

    public DragonTigerDealEngine(DragonTigerProperties properties) {
        this.properties = properties;
    }

    public DealOutcome deal() {
        return deal(null);
    }

    public DealOutcome deal(Long debugSeed) {
        Random random = debugSeed != null ? new Random(debugSeed) : SECURE_RANDOM;
        List<String> shoe = buildShoe(properties.getDeckCount());
        Collections.shuffle(shoe, random);
        PlayingCard dragon = PlayingCard.parse(shoe.get(0));
        PlayingCard tiger = PlayingCard.parse(shoe.get(1));
        DtWinner winner = resolveWinner(dragon.getRank(), tiger.getRank());
        return DealOutcome.builder()
                .dragonCard(dragon.getCode())
                .tigerCard(tiger.getCode())
                .dragonRank(dragon.getRank())
                .tigerRank(tiger.getRank())
                .dragonRed(dragon.isRed())
                .tigerRed(tiger.isRed())
                .winner(winner)
                .build();
    }

    public DealOutcome describe(String dragonCard, String tigerCard) {
        PlayingCard dragon = PlayingCard.parse(dragonCard);
        PlayingCard tiger = PlayingCard.parse(tigerCard);
        return DealOutcome.builder()
                .dragonCard(dragon.getCode())
                .tigerCard(tiger.getCode())
                .dragonRank(dragon.getRank())
                .tigerRank(tiger.getRank())
                .dragonRed(dragon.isRed())
                .tigerRed(tiger.isRed())
                .winner(resolveWinner(dragon.getRank(), tiger.getRank()))
                .build();
    }

    private DtWinner resolveWinner(int dragonRank, int tigerRank) {
        if (dragonRank > tigerRank) {
            return DtWinner.DRAGON;
        }
        if (tigerRank > dragonRank) {
            return DtWinner.TIGER;
        }
        return DtWinner.TIE;
    }

    private List<String> buildShoe(int deckCount) {
        List<String> cards = new ArrayList<>(deckCount * 52);
        for (int d = 0; d < deckCount; d++) {
            for (char rank : RANKS) {
                for (char suit : SUITS) {
                    cards.add("" + rank + suit);
                }
            }
        }
        return cards;
    }
}
