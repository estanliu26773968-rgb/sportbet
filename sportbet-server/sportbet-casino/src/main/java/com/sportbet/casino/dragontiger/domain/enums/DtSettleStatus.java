package com.sportbet.casino.dragontiger.domain.enums;

import lombok.Getter;

@Getter
public enum DtSettleStatus {
    WIN("WIN"),
    LOSE("LOSE");

    private final String code;

    DtSettleStatus(String code) {
        this.code = code;
    }
}
