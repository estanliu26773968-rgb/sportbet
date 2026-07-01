package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum BetType {

    PRE_MATCH("PRE_MATCH", "赛前"),
    LIVE("LIVE", "滚球");

    private final String code;
    private final String desc;

    BetType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BetType fromCode(String code) {
        for (BetType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的投注类型: " + code);
    }
}
