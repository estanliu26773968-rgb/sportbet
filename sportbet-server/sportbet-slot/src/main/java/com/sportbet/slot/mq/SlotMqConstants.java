package com.sportbet.slot.mq;

public final class SlotMqConstants {

    private SlotMqConstants() {
    }

    public static final String EXCHANGE_SLOT = "sportbet.slot";

    public static final String QUEUE_SLOT_SPIN = "slot.spin";
    public static final String QUEUE_SLOT_RESULT = "slot.result";
    public static final String QUEUE_SLOT_SETTLEMENT = "slot.settlement";
    public static final String QUEUE_SLOT_COMPENSATE = "slot.compensate";

    public static final String ROUTING_SPIN = "slot.spin";
    public static final String ROUTING_RESULT = "slot.result";
    public static final String ROUTING_SETTLEMENT = "slot.settlement";
    public static final String ROUTING_COMPENSATE = "slot.compensate";
}
