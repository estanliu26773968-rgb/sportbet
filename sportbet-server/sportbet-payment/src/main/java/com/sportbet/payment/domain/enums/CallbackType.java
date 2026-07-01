package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum CallbackType {

    RECHARGE("RECHARGE", "充值回调"),
    WITHDRAW("WITHDRAW", "提现回调");

    private final String code;
    private final String desc;

    CallbackType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
