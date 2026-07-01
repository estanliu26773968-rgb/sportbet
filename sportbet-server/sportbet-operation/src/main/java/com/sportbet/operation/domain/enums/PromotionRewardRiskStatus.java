package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum PromotionRewardRiskStatus {

    PENDING("PENDING", "待审核"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已拒绝"),
    BLACKLISTED("BLACKLISTED", "已拉黑");

    private final String code;
    private final String label;

    PromotionRewardRiskStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (PromotionRewardRiskStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
