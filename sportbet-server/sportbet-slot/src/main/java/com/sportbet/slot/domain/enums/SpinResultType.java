package com.sportbet.slot.domain.enums;

import lombok.Getter;

@Getter
public enum SpinResultType {

    NORMAL("NORMAL"),
    FREE_SPIN("FREE_SPIN"),
    JACKPOT("JACKPOT");

    private final String code;

    SpinResultType(String code) {
        this.code = code;
    }

    public static SpinResultType fromCode(String code) {
        for (SpinResultType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return NORMAL;
    }
}
