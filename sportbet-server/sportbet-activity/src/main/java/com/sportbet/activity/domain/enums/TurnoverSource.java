package com.sportbet.activity.domain.enums;

import lombok.Getter;

@Getter
public enum TurnoverSource {

    SPORT_BET("SPORT_BET", "体育投注"),
    CASINO_BET("CASINO_BET", "百家乐投注"),
    SLOT_SPIN("SLOT_SPIN", "老虎机旋转"),
    LOTTERY_BET("LOTTERY_BET", "彩票投注");

    private final String code;
    private final String desc;

    TurnoverSource(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static TurnoverSource fromCode(String code) {
        for (TurnoverSource source : values()) {
            if (source.code.equalsIgnoreCase(code)) {
                return source;
            }
        }
        throw new IllegalArgumentException("不支持的流水来源: " + code);
    }
}
