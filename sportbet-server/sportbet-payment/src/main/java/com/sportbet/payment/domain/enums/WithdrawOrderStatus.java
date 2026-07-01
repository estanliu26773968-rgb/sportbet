package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum WithdrawOrderStatus {

    PENDING_AUDIT(0, "待审核"),
    APPROVED(1, "审核通过"),
    PAYING(2, "打款中"),
    SUCCESS(3, "成功"),
    REJECTED(4, "拒绝"),
    FAILED(5, "失败");

    private final int code;
    private final String desc;

    WithdrawOrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static WithdrawOrderStatus fromCode(int code) {
        for (WithdrawOrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING_AUDIT;
    }
}
