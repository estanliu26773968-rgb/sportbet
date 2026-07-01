package com.sportbet.finance.domain.enums;

import lombok.Getter;

@Getter
public enum FinanceRiskType {
    LARGE_RECHARGE("LARGE_RECHARGE", "大额充值", 70),
    LARGE_WITHDRAW("LARGE_WITHDRAW", "大额提现", 75),
    FREQUENT_WITHDRAW("FREQUENT_WITHDRAW", "频繁提现", 60),
    ARBITRAGE("ARBITRAGE", "套利充值", 85),
    CYCLE_RW("CYCLE_RW", "循环充提", 80),
    HEDGE_BET("HEDGE_BET", "对刷行为", 90),
    ABNORMAL_TURNOVER("ABNORMAL_TURNOVER", "异常流水", 65);

    private final String code;
    private final String label;
    private final int defaultScore;

    FinanceRiskType(String code, String label, int defaultScore) {
        this.code = code;
        this.label = label;
        this.defaultScore = defaultScore;
    }

    public static String labelOf(String code) {
        for (FinanceRiskType t : values()) {
            if (t.code.equals(code)) return t.label;
        }
        return code;
    }
}
