package com.sportbet.lottery.mq;

public final class LotteryMqConstants {

    private LotteryMqConstants() {
    }

    public static final String EXCHANGE_LOTTERY = "sportbet.lottery";

    public static final String QUEUE_LOTTERY_BET = "lottery.bet";
    public static final String QUEUE_LOTTERY_RESULT = "lottery.result";
    public static final String QUEUE_LOTTERY_SETTLEMENT = "lottery.settlement";
    public static final String QUEUE_LOTTERY_CHASE = "lottery.chase";

    public static final String ROUTING_BET = "lottery.bet";
    public static final String ROUTING_RESULT = "lottery.result";
    public static final String ROUTING_SETTLEMENT = "lottery.settlement";
    public static final String ROUTING_CHASE = "lottery.chase";
}
