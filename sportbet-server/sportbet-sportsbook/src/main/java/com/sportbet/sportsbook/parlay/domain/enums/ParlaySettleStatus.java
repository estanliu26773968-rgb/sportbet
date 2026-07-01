package com.sportbet.sportsbook.parlay.domain.enums;

import lombok.Getter;

@Getter
public enum ParlaySettleStatus {

    WIN("WIN"),
    LOSE("LOSE"),
    VOID("VOID"),
    CANCEL("CANCEL"),
    HALF_WIN("HALF_WIN"),
    HALF_LOSE("HALF_LOSE");

    private final String code;

    ParlaySettleStatus(String code) {
        this.code = code;
    }

    public static ParlaySettleStatus fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ParlaySettleStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        return null;
    }
}
