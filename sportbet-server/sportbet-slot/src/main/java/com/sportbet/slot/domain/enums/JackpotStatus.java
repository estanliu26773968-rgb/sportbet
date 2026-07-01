package com.sportbet.slot.domain.enums;

import lombok.Getter;

@Getter
public enum JackpotStatus {

    PENDING(0, "待发放"),
    PAID(1, "已发放"),
    FAILED(2, "失败");

    private final int code;
    private final String desc;

    JackpotStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
