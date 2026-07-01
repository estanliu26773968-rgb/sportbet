package com.sportbet.casino.dragontiger.engine.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PlayingCard {

    private final String code;
    private final int rank;
    private final char suit;
    private final boolean red;

    public static PlayingCard parse(String code) {
        if (code == null || code.length() != 2) {
            throw new IllegalArgumentException("Invalid card code: " + code);
        }
        char rankChar = code.charAt(0);
        char suit = code.charAt(1);
        int rank = rankValue(rankChar);
        boolean red = suit == 'H' || suit == 'D';
        return PlayingCard.builder()
                .code(code)
                .rank(rank)
                .suit(suit)
                .red(red)
                .build();
    }

    public static int rankValue(char rankChar) {
        return switch (rankChar) {
            case 'A' -> 1;
            case 'T' -> 10;
            case 'J' -> 11;
            case 'Q' -> 12;
            case 'K' -> 13;
            default -> {
                if (rankChar >= '2' && rankChar <= '9') {
                    yield rankChar - '0';
                }
                throw new IllegalArgumentException("Invalid rank: " + rankChar);
            }
        };
    }
}
