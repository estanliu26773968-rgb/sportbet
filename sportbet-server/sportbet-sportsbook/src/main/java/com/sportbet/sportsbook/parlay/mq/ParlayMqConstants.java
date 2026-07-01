package com.sportbet.sportsbook.parlay.mq;

public final class ParlayMqConstants {

    public static final String ORDER_PREFIX = "PL";

    public static final String QUEUE_PARLAY_BET_PLACED = "sportsbook.parlay.bet.placed";
    public static final String QUEUE_PARLAY_WALLET_CONFIRM = "sportsbook.parlay.wallet.confirm";
    public static final String QUEUE_PARLAY_SETTLEMENT = "sportsbook.parlay.settlement";

    public static final String ROUTING_PARLAY_BET_PLACED = "sportsbook.parlay.bet.placed";
    public static final String ROUTING_PARLAY_SETTLEMENT = "sportsbook.parlay.settlement";

    private ParlayMqConstants() {
    }
}
