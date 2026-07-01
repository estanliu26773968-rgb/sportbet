package com.sportbet.casino.blackjack.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HandState {

    @Builder.Default
    private List<PlayingCard> cards = new ArrayList<>();

    private boolean stood;
    private boolean doubled;

    public List<String> cardCodes() {
        return cards.stream().map(PlayingCard::code).toList();
    }
}
