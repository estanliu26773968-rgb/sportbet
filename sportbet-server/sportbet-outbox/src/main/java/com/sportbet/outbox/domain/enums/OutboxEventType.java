package com.sportbet.outbox.domain.enums;

public enum OutboxEventType {
    WALLET_FREEZE,
    WALLET_SETTLE,
    WALLET_UNFREEZE,
    BET_PLACED,
    PAYMENT_SUCCESS
}
