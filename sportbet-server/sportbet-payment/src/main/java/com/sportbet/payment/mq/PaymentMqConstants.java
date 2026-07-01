package com.sportbet.payment.mq;

public final class PaymentMqConstants {

    private PaymentMqConstants() {
    }

    public static final String EXCHANGE_PAYMENT = "sportbet.payment";

    public static final String QUEUE_PAYMENT_CALLBACK = "payment.callback";
    public static final String QUEUE_PAYMENT_SUCCESS = "payment.success";
    public static final String QUEUE_PAYMENT_RECONCILIATION = "payment.reconciliation";

    public static final String ROUTING_CALLBACK = "payment.callback";
    public static final String ROUTING_SUCCESS = "payment.success";
    public static final String ROUTING_RECONCILIATION = "payment.reconciliation";
}
