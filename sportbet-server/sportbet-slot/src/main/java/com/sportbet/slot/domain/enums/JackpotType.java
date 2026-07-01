package com.sportbet.slot.domain.enums;

import lombok.Getter;

@Getter
public enum JackpotType {

    MINI("MINI"),
    MINOR("MINOR"),
    MAJOR("MAJOR"),
    GRAND("GRAND");

    private final String code;

    JackpotType(String code) {
        this.code = code;
    }
}
