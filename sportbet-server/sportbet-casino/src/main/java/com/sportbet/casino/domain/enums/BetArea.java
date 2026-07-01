package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum BetArea {

    BANKER("BANKER", "庄"),
    PLAYER("PLAYER", "闲"),
    TIE("TIE", "和");

    private final String code;
    private final String desc;

    BetArea(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BetArea fromCode(String code) {
        for (BetArea area : values()) {
            if (area.code.equalsIgnoreCase(code)) {
                return area;
            }
        }
        throw new IllegalArgumentException("不支持下注区域: " + code);
    }
}
