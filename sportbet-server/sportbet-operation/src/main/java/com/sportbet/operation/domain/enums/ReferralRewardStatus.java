package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum ReferralRewardStatus {

    PENDING_STAT("PENDING_STAT", "待统计"),
    PENDING_AUDIT("PENDING_AUDIT", "待审核"),
    PENDING_ISSUE("PENDING_ISSUE", "待发放"),
    ISSUED("ISSUED", "已发放"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String label;

    ReferralRewardStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (ReferralRewardStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
