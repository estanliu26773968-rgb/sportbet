package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum SettleResult {

    WIN("WIN"),
    LOSE("LOSE"),
    HALF_WIN("HALF_WIN"),
    HALF_LOSE("HALF_LOSE"),
    VOID("VOID");

    private final String code;

    SettleResult(String code) {
        this.code = code;
    }
}
