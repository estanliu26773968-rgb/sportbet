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
public class BlackjackGameContext {

    @Builder.Default
    private List<String> remainingCards = new ArrayList<>();

    @Builder.Default
    private HandState playerHand = HandState.builder().build();

    @Builder.Default
    private HandState dealerHand = HandState.builder().build();

    private boolean dealerHoleRevealed;
}
