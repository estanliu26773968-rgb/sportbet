package com.sportbet.agent.commission.domain.enums;

import lombok.Getter;

@Getter
public enum CommissionSettleCycle {

    DAILY("DAILY", "每日结算"),
    WEEKLY("WEEKLY", "每周结算"),
    MONTHLY("MONTHLY", "每月结算");

    private final String code;
    private final String label;

    CommissionSettleCycle(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (CommissionSettleCycle cycle : values()) {
            if (cycle.code.equals(code)) {
                return cycle.label;
            }
        }
        return code;
    }
}
