package com.sportbet.casino.dragontiger.domain.enums;

import lombok.Getter;

@Getter
public enum DtOrderStatus {
    SETTLED("SETTLED"),
    CANCELLED("CANCELLED");

    private final String code;

    DtOrderStatus(String code) {
        this.code = code;
    }
}
