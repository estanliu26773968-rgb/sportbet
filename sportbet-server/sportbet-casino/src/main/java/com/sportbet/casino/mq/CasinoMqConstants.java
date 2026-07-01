package com.sportbet.casino.mq;

public final class CasinoMqConstants {

    private CasinoMqConstants() {
    }

    public static final String EXCHANGE_CASINO = "sportbet.casino";

    public static final String QUEUE_CASINO_BET = "casino.bet";
    public static final String QUEUE_CASINO_RESULT = "casino.result";
    public static final String QUEUE_CASINO_SETTLEMENT = "casino.settlement";
    public static final String QUEUE_CASINO_COMPENSATE = "casino.compensate";

    public static final String ROUTING_BET = "casino.bet";
    public static final String ROUTING_RESULT = "casino.result";
    public static final String ROUTING_SETTLEMENT = "casino.settlement";
    public static final String ROUTING_COMPENSATE = "casino.compensate";
}
