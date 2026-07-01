package com.sportbet.casino.blackjack.domain.enums;

import lombok.Getter;

@Getter
public enum BjSettleStatus {

    WIN("WIN"),
    LOSE("LOSE"),
    PUSH("PUSH");

    private final String code;

    BjSettleStatus(String code) {
        this.code = code;
    }
}
