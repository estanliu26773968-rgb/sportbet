package com.sportbet.casino.blackjack.mq;

public final class BlackjackMqConstants {

    private BlackjackMqConstants() {
    }

    public static final String ORDER_PREFIX = "BJ";
    public static final String AGGREGATE_TYPE = "BLACKJACK_ORDER";
    public static final String IDEMPOTENT_PREFIX = "BLACKJACK";

    public static final String EXCHANGE_BLACKJACK = "sportbet.blackjack";

    public static final String QUEUE_GAME_CREATED = "blackjack.game.created";
    public static final String QUEUE_GAME_SETTLED = "blackjack.game.settled";
    public static final String QUEUE_WALLET_CONFIRM = "blackjack.wallet.confirm";

    public static final String ROUTING_GAME_CREATED = "blackjack.game.created";
    public static final String ROUTING_GAME_SETTLED = "blackjack.game.settled";
}
