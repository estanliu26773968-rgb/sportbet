package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum SportType {

    FOOTBALL("FOOTBALL", "足球"),
    BASKETBALL("BASKETBALL", "篮球");

    private final String code;
    private final String desc;

    SportType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SportType fromCode(String code) {
        for (SportType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的体育类型: " + code);
    }
}
