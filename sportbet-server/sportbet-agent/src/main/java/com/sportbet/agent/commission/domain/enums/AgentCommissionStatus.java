package com.sportbet.agent.commission.domain.enums;

import lombok.Getter;

@Getter
public enum AgentCommissionStatus {

    PENDING_SETTLE("PENDING_SETTLE", "待结算"),
    PENDING_AUDIT("PENDING_AUDIT", "待审核"),
    PENDING_ISSUE("PENDING_ISSUE", "待发放"),
    ISSUED("ISSUED", "已发放"),
    REJECTED("REJECTED", "已拒绝");

    private final String code;
    private final String label;

    AgentCommissionStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (AgentCommissionStatus status : values()) {
            if (status.code.equals(code)) {
                return status.label;
            }
        }
        return code;
    }
}
