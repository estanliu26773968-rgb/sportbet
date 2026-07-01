package com.sportbet.casino.roulette.domain.enums;

import lombok.Getter;

@Getter
public enum RlBetType {

    RED("RED"),
    BLACK("BLACK"),
    ODD("ODD"),
    EVEN("EVEN"),
    STRAIGHT("STRAIGHT"),
    DOZEN_1("DOZEN_1"),
    DOZEN_2("DOZEN_2"),
    DOZEN_3("DOZEN_3");

    private final String code;

    RlBetType(String code) {
        this.code = code;
    }

    public static RlBetType fromCode(String code) {
        for (RlBetType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown roulette bet type: " + code);
    }
}
