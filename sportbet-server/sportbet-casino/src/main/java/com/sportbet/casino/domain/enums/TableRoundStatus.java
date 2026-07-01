package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum TableRoundStatus {

    OPEN("OPEN"),
    BETTING("BETTING"),
    DRAWING("DRAWING"),
    SETTLED("SETTLED"),
    CLOSED("CLOSED");

    private final String code;

    TableRoundStatus(String code) {
        this.code = code;
    }

    public static TableRoundStatus fromCode(String code) {
        for (TableRoundStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        return BETTING;
    }
}
