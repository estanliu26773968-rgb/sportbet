package com.sportbet.crypto.domain.enums;

import lombok.Getter;

@Getter
public enum CryptoRechargeStatus {

    PENDING(0, "待确认"),
    CONFIRMING(1, "确认中"),
    CREDITED(2, "已入账"),
    ABNORMAL(3, "异常");

    private final int code;
    private final String desc;

    CryptoRechargeStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CryptoRechargeStatus fromCode(int code) {
        for (CryptoRechargeStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }
}
