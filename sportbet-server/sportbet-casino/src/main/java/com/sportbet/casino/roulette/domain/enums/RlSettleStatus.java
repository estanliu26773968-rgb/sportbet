package com.sportbet.casino.roulette.domain.enums;

import lombok.Getter;

@Getter
public enum RlSettleStatus {

    WIN("WIN"),
    LOSE("LOSE");

    private final String code;

    RlSettleStatus(String code) {
        this.code = code;
    }
}
