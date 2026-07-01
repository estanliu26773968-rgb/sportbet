package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum AccountChangeStatus {

    SUCCESS("SUCCESS", "成功"),
    PENDING("PENDING", "处理中"),
    FAILED("FAILED", "失败"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String label;

    AccountChangeStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (AccountChangeStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
