package com.sportbet.wallet.domain.enums;

import lombok.Getter;

@Getter
public enum LedgerDirection {

    IN("IN"),
    OUT("OUT"),
    FREEZE("FREEZE"),
    UNFREEZE("UNFREEZE");

    private final String code;

    LedgerDirection(String code) {
        this.code = code;
    }
}
