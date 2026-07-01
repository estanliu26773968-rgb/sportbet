package com.sportbet.casino.baccarat.mq;

public final class BaccaratMqConstants {

    private BaccaratMqConstants() {
    }

    public static final String EXCHANGE_BACCARAT = "sportbet.baccarat";

    public static final String QUEUE_BET = "baccarat.bet";
    public static final String QUEUE_SETTLEMENT = "baccarat.settlement";
    public static final String QUEUE_WALLET_CONFIRM = "baccarat.wallet.confirm";

    public static final String ROUTING_BET = "baccarat.bet";
    public static final String ROUTING_SETTLEMENT = "baccarat.settlement";
}
