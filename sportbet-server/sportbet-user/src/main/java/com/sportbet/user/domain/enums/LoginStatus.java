package com.sportbet.user.domain.enums;

import lombok.Getter;

@Getter
public enum LoginStatus {

    FAIL(0, "失败"),
    SUCCESS(1, "成功");

    private final int code;
    private final String desc;

    LoginStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
