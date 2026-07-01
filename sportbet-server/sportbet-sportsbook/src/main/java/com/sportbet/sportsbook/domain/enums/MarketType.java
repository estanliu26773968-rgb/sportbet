package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum MarketType {

    ONE_X_TWO("1X2", "胜平负"),
    HANDICAP("HANDICAP", "让分盘"),
    OVER_UNDER("OVER_UNDER", "总分盘"),
    MONEYLINE_HOME("MONEYLINE_HOME", "独赢-主胜"),
    MONEYLINE_AWAY("MONEYLINE_AWAY", "独赢-客胜"),
    MONEYLINE_DRAW("MONEYLINE_DRAW", "独赢-和局");

    private final String code;
    private final String desc;

    MarketType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MarketType fromCode(String code) {
        for (MarketType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的玩法: " + code);
    }

    public boolean isMoneyline() {
        return this == MONEYLINE_HOME || this == MONEYLINE_AWAY || this == MONEYLINE_DRAW;
    }

    public static boolean isMoneylineCode(String code) {
        if (code == null) {
            return false;
        }
        return MONEYLINE_HOME.code.equalsIgnoreCase(code)
                || MONEYLINE_AWAY.code.equalsIgnoreCase(code)
                || MONEYLINE_DRAW.code.equalsIgnoreCase(code);
    }
}
