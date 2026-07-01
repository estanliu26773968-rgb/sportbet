package com.sportbet.wallet.domain.enums;

import lombok.Getter;

@Getter
public enum FreezeStatus {

    FROZEN(0),
    UNFROZEN(1),
    DEBITED(2);

    private final int code;

    FreezeStatus(int code) {
        this.code = code;
    }
}
