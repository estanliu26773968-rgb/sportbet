package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum CallbackProcessStatus {

    PENDING(0, "待处理"),
    PROCESSED(1, "已处理"),
    FAILED(2, "失败"),
    DUPLICATE(3, "重复");

    private final int code;
    private final String desc;

    CallbackProcessStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
