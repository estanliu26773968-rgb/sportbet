package com.sportbet.wallet.domain.enums;

import lombok.Getter;

@Getter
public enum AccountType {

    FIAT("FIAT"),
    USDT("USDT");

    private final String code;

    AccountType(String code) {
        this.code = code;
    }
}
