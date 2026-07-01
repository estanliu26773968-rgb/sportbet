package com.sportbet.crypto.mq;

public final class CryptoMqConstants {

    private CryptoMqConstants() {
    }

    public static final String EXCHANGE_CRYPTO = "sportbet.crypto";

    public static final String QUEUE_CRYPTO_RECHARGE = "crypto.recharge";
    public static final String QUEUE_CRYPTO_WITHDRAW = "crypto.withdraw";
    public static final String QUEUE_CRYPTO_CONFIRMATION = "crypto.confirmation";
    public static final String QUEUE_CRYPTO_COMPENSATE = "crypto.compensate";

    public static final String ROUTING_RECHARGE = "crypto.recharge";
    public static final String ROUTING_WITHDRAW = "crypto.withdraw";
    public static final String ROUTING_CONFIRMATION = "crypto.confirmation";
    public static final String ROUTING_COMPENSATE = "crypto.compensate";
}
