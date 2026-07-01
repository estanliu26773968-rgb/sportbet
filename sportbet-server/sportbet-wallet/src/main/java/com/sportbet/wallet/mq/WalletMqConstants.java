package com.sportbet.wallet.mq;

public final class WalletMqConstants {

    private WalletMqConstants() {
    }

    public static final String EXCHANGE_WALLET = "sportbet.wallet";

    public static final String QUEUE_WALLET_LEDGER = "wallet.ledger";
    public static final String QUEUE_WALLET_FREEZE = "wallet.freeze";
    public static final String QUEUE_WALLET_SETTLEMENT = "wallet.settlement";
    public static final String QUEUE_WALLET_COMPENSATE = "wallet.compensate";
    public static final String QUEUE_WALLET_CONFIRMED = "wallet.confirmed";

    public static final String ROUTING_LEDGER = "wallet.ledger";
    public static final String ROUTING_FREEZE = "wallet.freeze";
    public static final String ROUTING_SETTLEMENT = "wallet.settlement";
    public static final String ROUTING_COMPENSATE = "wallet.compensate";
    public static final String ROUTING_CONFIRMED = "wallet.confirmed";
}
