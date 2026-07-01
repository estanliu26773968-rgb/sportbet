package com.sportbet.finance.domain.enums;

import lombok.Getter;

@Getter
public enum FinanceAdjustStatus {
    PENDING("PENDING", "待审批"),
    APPROVED("APPROVED", "已批准"),
    REJECTED("REJECTED", "已拒绝"),
    EXECUTED("EXECUTED", "已执行");

    private final String code;
    private final String label;

    FinanceAdjustStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (FinanceAdjustStatus s : values()) {
            if (s.code.equals(code)) return s.label;
        }
        return code;
    }
}
