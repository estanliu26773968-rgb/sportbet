package com.sportbet.casino.blackjack.engine.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GameRound {

    private HandState playerHand;
    private HandState dealerHand;
    private boolean dealerHoleRevealed;
}
