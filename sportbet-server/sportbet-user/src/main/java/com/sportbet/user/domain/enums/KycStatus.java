package com.sportbet.user.domain.enums;

import lombok.Getter;

@Getter
public enum KycStatus {

    NOT_SUBMITTED(0, "未认证"),
    PENDING(1, "审核中"),
    APPROVED(2, "已通过"),
    REJECTED(3, "已拒绝");

    private final int code;
    private final String desc;

    KycStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
