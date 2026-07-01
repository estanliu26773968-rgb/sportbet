package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum DetailResult {

    WIN("WIN"),
    LOSE("LOSE"),
    VOID("VOID");

    private final String code;

    DetailResult(String code) {
        this.code = code;
    }
}
