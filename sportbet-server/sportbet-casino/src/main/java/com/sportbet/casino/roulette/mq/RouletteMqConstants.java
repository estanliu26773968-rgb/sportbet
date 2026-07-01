package com.sportbet.casino.roulette.mq;

public final class RouletteMqConstants {

    private RouletteMqConstants() {
    }

    public static final String ORDER_PREFIX = "RL";
    public static final String AGGREGATE_TYPE = "ROULETTE_ORDER";
    public static final String IDEMPOTENT_PREFIX = "ROULETTE";

    public static final String EXCHANGE_ROULETTE = "sportbet.roulette";

    public static final String QUEUE_SPIN_CREATED = "roulette.spin.created";
    public static final String QUEUE_SPIN_SETTLED = "roulette.spin.settled";
    public static final String QUEUE_WALLET_CONFIRM = "roulette.wallet.confirm";

    public static final String ROUTING_SPIN_CREATED = "roulette.spin.created";
    public static final String ROUTING_SPIN_SETTLED = "roulette.spin.settled";
}
