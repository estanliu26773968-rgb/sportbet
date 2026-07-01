package com.sportbet.vip.domain.enums;

import lombok.Getter;

@Getter
public enum VipRewardType {
    UPGRADE("UPGRADE", "升级礼金"),
    WEEKLY("WEEKLY", "周礼金"),
    MONTHLY("MONTHLY", "月礼金"),
    BIRTHDAY("BIRTHDAY", "生日礼金"),
    RESCUE("RESCUE", "救援金"),
    REBATE("REBATE", "返水");

    private final String code;
    private final String label;

    VipRewardType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (VipRewardType t : values()) {
            if (t.code.equals(code)) {
                return t.label;
            }
        }
        return code;
    }
}
