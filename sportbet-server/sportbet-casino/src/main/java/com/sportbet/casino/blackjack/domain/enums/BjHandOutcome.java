package com.sportbet.casino.blackjack.domain.enums;

import lombok.Getter;

@Getter
public enum BjHandOutcome {

    WIN("WIN"),
    LOSE("LOSE"),
    PUSH("PUSH"),
    BLACKJACK("BLACKJACK");

    private final String code;

    BjHandOutcome(String code) {
        this.code = code;
    }
}
