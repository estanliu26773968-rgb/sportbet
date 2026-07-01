package com.sportbet.finance.domain.enums;

import lombok.Getter;

@Getter
public enum FinanceWithdrawStatus {
    PENDING("PENDING", "待审核"),
    RISK_REVIEW("RISK_REVIEW", "风控中"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已拒绝"),
    PAID("PAID", "已打款");

    private final String code;
    private final String label;

    FinanceWithdrawStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (FinanceWithdrawStatus s : values()) {
            if (s.code.equals(code)) return s.label;
        }
        return code;
    }
}
