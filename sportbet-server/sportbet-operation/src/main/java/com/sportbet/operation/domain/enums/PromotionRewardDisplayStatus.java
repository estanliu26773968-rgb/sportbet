package com.sportbet.operation.domain.enums;

import lombok.Getter;

/**
 * 前台档位展示状态（含计算态）：
 * NOT_QUALIFIED -> CLAIMABLE -> PENDING_REVIEW -> ISSUED
 * 过期未领 -> EXPIRED；驳回 -> REJECTED
 */
@Getter
public enum PromotionRewardDisplayStatus {

    NOT_QUALIFIED("NOT_QUALIFIED", "未达标"),
    CLAIMABLE("CLAIMABLE", "待领取"),
    PENDING_REVIEW("PENDING_REVIEW", "审核中"),
    ISSUED("ISSUED", "已领取"),
    EXPIRED("EXPIRED", "已过期"),
    REJECTED("REJECTED", "已拒绝");

    private final String code;
    private final String label;

    PromotionRewardDisplayStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (PromotionRewardDisplayStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
