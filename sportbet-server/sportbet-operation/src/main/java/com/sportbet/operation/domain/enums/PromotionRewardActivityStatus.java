package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum PromotionRewardActivityStatus {

    DRAFT("DRAFT", "草稿"),
    ENABLED("ENABLED", "启用"),
    DISABLED("DISABLED", "停用"),
    ENDED("ENDED", "已结束");

    private final String code;
    private final String label;

    PromotionRewardActivityStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (PromotionRewardActivityStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
