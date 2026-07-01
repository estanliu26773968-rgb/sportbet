package com.sportbet.activity.mq;

public final class ActivityMqConstants {

    private ActivityMqConstants() {
    }

    public static final String EXCHANGE_ACTIVITY = "sportbet.activity";

    public static final String QUEUE_ACTIVITY_SIGNUP = "activity.signup";
    public static final String QUEUE_ACTIVITY_REWARD = "activity.reward";
    public static final String QUEUE_ACTIVITY_TURNOVER = "activity.turnover";
    public static final String QUEUE_ACTIVITY_COMPENSATE = "activity.compensate";

    public static final String ROUTING_SIGNUP = "activity.signup";
    public static final String ROUTING_REWARD = "activity.reward";
    public static final String ROUTING_TURNOVER = "activity.turnover";
    public static final String ROUTING_COMPENSATE = "activity.compensate";
}
