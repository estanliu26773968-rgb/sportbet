package com.sportbet.casino.blackjack.domain.enums;

import lombok.Getter;

@Getter
public enum BjOrderStatus {

    PENDING("PENDING"),
    PLAYING("PLAYING"),
    SETTLING("SETTLING"),
    SETTLED("SETTLED"),
    CANCELLED("CANCELLED");

    private final String code;

    BjOrderStatus(String code) {
        this.code = code;
    }
}
