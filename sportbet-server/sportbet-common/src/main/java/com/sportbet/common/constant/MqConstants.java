package com.sportbet.common.constant;

public final class MqConstants {

    private MqConstants() {
    }

    public static final String EXCHANGE_PAYMENT = "sportbet.payment";
    public static final String EXCHANGE_WALLET = "sportbet.wallet";
    public static final String EXCHANGE_BETTING = "sportbet.betting";
    public static final String EXCHANGE_CASINO = "sportbet.casino";
    public static final String EXCHANGE_SLOT = "sportbet.slot";
    public static final String EXCHANGE_NOTIFY = "sportbet.notify";
    public static final String EXCHANGE_RISK = "sportbet.risk";
    public static final String EXCHANGE_VIP = "sportbet.vip";
    public static final String EXCHANGE_AGENT = "sportbet.agent";

    public static final String QUEUE_PAYMENT_CREDIT = "payment.credit";
    public static final String QUEUE_WALLET_DEBIT = "wallet.debit";
    public static final String QUEUE_WALLET_LEDGER = "wallet.ledger";
    public static final String QUEUE_RISK_EVALUATE = "risk.evaluate";
    public static final String QUEUE_VIP_UPGRADE = "vip.upgrade";
    public static final String QUEUE_AGENT_COMMISSION_SETTLE = "agent.commission.settle";
    public static final String QUEUE_MESSAGE_PUSH = "message.push";
    public static final String QUEUE_USDT_CREDIT = "usdt.credit";
    public static final String QUEUE_BETTING_SETTLE = "betting.settle";
    public static final String QUEUE_CASINO_SETTLE = "casino.settle";
    public static final String QUEUE_SLOT_SETTLE = "slot.settle";
    public static final String QUEUE_LOTTERY_PRIZE = "lottery.prize";
    public static final String QUEUE_AGENT_COMMISSION = "agent.commission";
    public static final String QUEUE_ACTIVITY_REWARD = "activity.reward";
}
