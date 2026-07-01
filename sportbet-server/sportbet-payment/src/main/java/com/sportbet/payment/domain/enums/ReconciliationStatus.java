package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum ReconciliationStatus {

    RECONCILING(0, "对账中"),
    MATCHED(1, "一致"),
    DIFF(2, "有差异"),
    PROCESSED(3, "已处理");

    private final int code;
    private final String desc;

    ReconciliationStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReconciliationStatus fromCode(int code) {
        for (ReconciliationStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return RECONCILING;
    }
}
