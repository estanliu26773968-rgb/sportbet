package com.sportbet.sportsbook.mq;

public final class SportsbookMqConstants {

    private SportsbookMqConstants() {
    }

    public static final String EXCHANGE_SPORTSBOOK = "sportbet.sportsbook";

    public static final String QUEUE_SPORTSBOOK_BET = "sportsbook.bet";
    public static final String QUEUE_SPORTSBOOK_RESULT = "sportsbook.result";
    public static final String QUEUE_SPORTSBOOK_SETTLEMENT = "sportsbook.settlement";
    public static final String QUEUE_SPORTSBOOK_COMPENSATE = "sportsbook.compensate";

    public static final String ROUTING_BET = "sportsbook.bet";
    public static final String ROUTING_RESULT = "sportsbook.result";
    public static final String ROUTING_SETTLEMENT = "sportsbook.settlement";
    public static final String ROUTING_COMPENSATE = "sportsbook.compensate";
}
