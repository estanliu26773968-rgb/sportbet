package com.sportbet.agent.commission.domain.enums;

import lombok.Getter;

@Getter
public enum AgentCommissionRiskType {

    REBATE_ABUSE("REBATE_ABUSE", "刷返水"),
    HEDGE_BET("HEDGE_BET", "对刷"),
    LINKED_ACCOUNT("LINKED_ACCOUNT", "关联账号"),
    ABNORMAL_TURNOVER("ABNORMAL_TURNOVER", "异常流水");

    private final String code;
    private final String label;

    AgentCommissionRiskType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (AgentCommissionRiskType type : values()) {
            if (type.code.equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}
