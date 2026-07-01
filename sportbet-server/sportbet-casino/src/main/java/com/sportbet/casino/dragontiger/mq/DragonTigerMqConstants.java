package com.sportbet.casino.dragontiger.mq;

public final class DragonTigerMqConstants {

    private DragonTigerMqConstants() {
    }

    public static final String ORDER_PREFIX = "DT";
    public static final String AGGREGATE_TYPE = "DRAGON_TIGER_ORDER";
    public static final String IDEMPOTENT_PREFIX = "DRAGON_TIGER";

    public static final String EXCHANGE_DRAGON_TIGER = "sportbet.dragontiger";

    public static final String QUEUE_ROUND_CREATED = "dragontiger.round.created";
    public static final String QUEUE_ROUND_SETTLED = "dragontiger.round.settled";
    public static final String QUEUE_WALLET_CONFIRM = "dragontiger.wallet.confirm";

    public static final String ROUTING_ROUND_CREATED = "dragontiger.round.created";
    public static final String ROUTING_ROUND_SETTLED = "dragontiger.round.settled";
}
