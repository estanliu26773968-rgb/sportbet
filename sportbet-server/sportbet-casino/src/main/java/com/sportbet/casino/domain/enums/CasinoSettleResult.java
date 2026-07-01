package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum CasinoSettleResult {

    WIN("WIN"),
    LOSE("LOSE"),
    PUSH("PUSH"),
    TIE("TIE");

    private final String code;

    CasinoSettleResult(String code) {
        this.code = code;
    }
}
