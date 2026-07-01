package com.sportbet.agent.commission.domain.enums;

import lombok.Getter;

@Getter
public enum CommissionCalcMode {

    VALID_BET("VALID_BET", "有效投注比例返佣"),
    NET_LOSS("NET_LOSS", "净亏损返佣"),
    MIXED("MIXED", "混合模式");

    private final String code;
    private final String label;

    CommissionCalcMode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (CommissionCalcMode mode : values()) {
            if (mode.code.equals(code)) {
                return mode.label;
            }
        }
        return code;
    }
}
