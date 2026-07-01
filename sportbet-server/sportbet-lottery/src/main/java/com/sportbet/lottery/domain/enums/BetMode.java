package com.sportbet.lottery.domain.enums;

import lombok.Getter;

@Getter
public enum BetMode {

    SINGLE(1, "单式"),
    COMPOUND(2, "复式");

    private final int code;
    private final String desc;

    BetMode(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BetMode fromCode(Integer code) {
        if (code == null) {
            return SINGLE;
        }
        for (BetMode mode : values()) {
            if (mode.code == code) {
                return mode;
            }
        }
        return SINGLE;
    }
}
