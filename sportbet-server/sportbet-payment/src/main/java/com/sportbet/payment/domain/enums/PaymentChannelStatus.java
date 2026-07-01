package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum PaymentChannelStatus {

    DISABLED(0, "禁用"),
    ENABLED(1, "启用");

    private final int code;
    private final String desc;

    PaymentChannelStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
