package com.sportbet.operation.domain.enums;

import lombok.Getter;

/**
 * 领取记录状态机：
 * PENDING_REVIEW(审核中) -> APPROVED(待发放) -> ISSUED(已发放)
 * PENDING_REVIEW -> REJECTED(已拒绝)
 * 未领取且过期 -> EXPIRED(已过期，展示态)
 */
@Getter
public enum PromotionRewardRecordStatus {

    PENDING_REVIEW("PENDING_REVIEW", "审核中"),
    APPROVED("APPROVED", "待发放"),
    REJECTED("REJECTED", "已拒绝"),
    ISSUED("ISSUED", "已发放"),
    EXPIRED("EXPIRED", "已过期");

    private final String code;
    private final String label;

    PromotionRewardRecordStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (PromotionRewardRecordStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
