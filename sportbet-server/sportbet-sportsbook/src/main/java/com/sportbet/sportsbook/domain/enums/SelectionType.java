package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum SelectionType {

    HOME("HOME", "主"),
    DRAW("DRAW", "平"),
    AWAY("AWAY", "客"),
    OVER("OVER", "大"),
    UNDER("UNDER", "小");

    private final String code;
    private final String desc;

    SelectionType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SelectionType fromCode(String code) {
        for (SelectionType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的选项: " + code);
    }
}
