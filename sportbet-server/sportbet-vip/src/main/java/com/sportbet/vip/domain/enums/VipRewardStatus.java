package com.sportbet.vip.domain.enums;

import lombok.Getter;

@Getter
public enum VipRewardStatus {
    PENDING_CLAIM("PENDING_CLAIM", "待领取"),
    CLAIMED("CLAIMED", "已领取待发放"),
    ISSUED("ISSUED", "已发放"),
    REJECTED("REJECTED", "已拒绝"),
    EXPIRED("EXPIRED", "已过期");

    private final String code;
    private final String label;

    VipRewardStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (VipRewardStatus s : values()) {
            if (s.code.equals(code)) {
                return s.label;
            }
        }
        return code;
    }
}
