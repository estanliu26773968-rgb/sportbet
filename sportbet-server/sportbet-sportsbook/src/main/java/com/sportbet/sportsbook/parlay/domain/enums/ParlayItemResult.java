package com.sportbet.sportsbook.parlay.domain.enums;

import lombok.Getter;

@Getter
public enum ParlayItemResult {

    WIN("WIN"),
    LOSE("LOSE"),
    VOID("VOID"),
    HALF_WIN("HALF_WIN"),
    HALF_LOSE("HALF_LOSE");

    private final String code;

    ParlayItemResult(String code) {
        this.code = code;
    }

    public static ParlayItemResult fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ParlayItemResult result : values()) {
            if (result.code.equalsIgnoreCase(code)) {
                return result;
            }
        }
        return null;
    }
}
