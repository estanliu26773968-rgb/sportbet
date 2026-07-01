package com.sportbet.casino.blackjack.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayingCard {

    private String rank;
    private String suit;

    public String code() {
        return rank + suit;
    }

    public int pointValue() {
        return switch (rank) {
            case "A" -> 11;
            case "K", "Q", "J", "T" -> 10;
            default -> Integer.parseInt(rank);
        };
    }
}
