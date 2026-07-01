package com.sportbet.casino.blackjack.domain.enums;

import lombok.Getter;

@Getter
public enum BjAction {

    HIT("HIT"),
    STAND("STAND"),
    DOUBLE("DOUBLE"),
    SPLIT("SPLIT");

    private final String code;

    BjAction(String code) {
        this.code = code;
    }

    public static BjAction fromCode(String code) {
        for (BjAction action : values()) {
            if (action.code.equalsIgnoreCase(code)) {
                return action;
            }
        }
        throw new IllegalArgumentException("Unknown blackjack action: " + code);
    }
}
