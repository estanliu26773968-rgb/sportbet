package com.sportbet.crypto.domain.enums;

import lombok.Getter;

@Getter
public enum CryptoWithdrawStatus {

    PENDING_AUDIT(0, "待审核"),
    APPROVED(1, "审核通过"),
    BROADCASTING(2, "广播中"),
    SUCCESS(3, "成功"),
    FAILED(4, "失败"),
    REJECTED(5, "拒绝");

    private final int code;
    private final String desc;

    CryptoWithdrawStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CryptoWithdrawStatus fromCode(int code) {
        for (CryptoWithdrawStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING_AUDIT;
    }
}
