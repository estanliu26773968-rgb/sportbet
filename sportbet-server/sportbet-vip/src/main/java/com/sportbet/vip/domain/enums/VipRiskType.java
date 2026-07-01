package com.sportbet.vip.domain.enums;

import lombok.Getter;

@Getter
public enum VipRiskType {
    SAME_IP("SAME_IP", "同IP关联"),
    SAME_DEVICE("SAME_DEVICE", "同设备关联"),
    ARBITRAGE("ARBITRAGE", "套利账号"),
    ABNORMAL_BET("ABNORMAL_BET", "异常投注");

    private final String code;
    private final String label;

    VipRiskType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (VipRiskType t : values()) {
            if (t.code.equals(code)) {
                return t.label;
            }
        }
        return code;
    }
}
