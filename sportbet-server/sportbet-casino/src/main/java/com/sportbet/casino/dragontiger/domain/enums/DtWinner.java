package com.sportbet.casino.dragontiger.domain.enums;

import lombok.Getter;

@Getter
public enum DtWinner {
    DRAGON("DRAGON"),
    TIGER("TIGER"),
    TIE("TIE");

    private final String code;

    DtWinner(String code) {
        this.code = code;
    }
}
