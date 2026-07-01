package com.sportbet.casino.dragontiger.domain.enums;

import lombok.Getter;

@Getter
public enum DtBetType {
    DRAGON("DRAGON", "龙"),
    TIGER("TIGER", "虎"),
    TIE("TIE", "和"),
    DRAGON_ODD("DRAGON_ODD", "龙单"),
    DRAGON_EVEN("DRAGON_EVEN", "龙双"),
    TIGER_ODD("TIGER_ODD", "虎单"),
    TIGER_EVEN("TIGER_EVEN", "虎双"),
    RED("RED", "红"),
    BLACK("BLACK", "黑");

    private final String code;
    private final String desc;

    DtBetType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static DtBetType fromCode(String code) {
        for (DtBetType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知龙虎玩法: " + code);
    }
}
