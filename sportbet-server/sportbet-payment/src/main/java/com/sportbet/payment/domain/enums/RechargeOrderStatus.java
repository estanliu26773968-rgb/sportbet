package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum RechargeOrderStatus {

    PENDING(0, "待支付"),
    PAYING(1, "支付中"),
    SUCCESS(2, "成功"),
    FAIL(3, "失败"),
    TIMEOUT(4, "超时");

    private final int code;
    private final String desc;

    RechargeOrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RechargeOrderStatus fromCode(int code) {
        for (RechargeOrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }
}
