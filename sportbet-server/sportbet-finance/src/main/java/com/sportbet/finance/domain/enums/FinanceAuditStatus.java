package com.sportbet.finance.domain.enums;

import lombok.Getter;

@Getter
public enum FinanceAuditStatus {
    PENDING("PENDING", "待审核"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败"),
    REJECTED("REJECTED", "已驳回");

    private final String code;
    private final String label;

    FinanceAuditStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        for (FinanceAuditStatus s : values()) {
            if (s.code.equals(code)) return s.label;
        }
        return code;
    }
}
