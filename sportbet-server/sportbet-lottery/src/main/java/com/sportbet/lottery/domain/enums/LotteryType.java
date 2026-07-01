package com.sportbet.lottery.domain.enums;

import lombok.Getter;

@Getter
public enum LotteryType {

    SSQ("SSQ", "双色球");

    private final String code;
    private final String desc;

    LotteryType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static LotteryType fromCode(String code) {
        for (LotteryType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的彩种: " + code);
    }
}
