package com.sportbet.casino.roulette.domain.enums;

import lombok.Getter;

@Getter
public enum RlOrderStatus {

    PENDING("PENDING"),
    SETTLED("SETTLED"),
    CANCELLED("CANCELLED");

    private final String code;

    RlOrderStatus(String code) {
        this.code = code;
    }
}
