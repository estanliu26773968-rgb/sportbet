package com.sportbet.casino.baccarat.enums;

import lombok.Getter;

@Getter
public enum BaccaratBetArea {

    BANKER("BANKER", "庄"),
    PLAYER("PLAYER", "闲"),
    TIE("TIE", "和"),
    BANKER_PAIR("BANKER_PAIR", "庄对"),
    PLAYER_PAIR("PLAYER_PAIR", "闲对"),
    ANY_PAIR("ANY_PAIR", "任意对子"),
    PERFECT_PAIR("PERFECT_PAIR", "完美对子"),
    LUCKY_6("LUCKY_6", "幸运6"),
    SUPER_6("SUPER_6", "超级6"),
    PANDA_8("PANDA_8", "熊猫8"),
    DRAGON_BONUS("DRAGON_BONUS", "龙宝");

    private final String code;
    private final String desc;

    BaccaratBetArea(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BaccaratBetArea fromCode(String code) {
        for (BaccaratBetArea area : values()) {
            if (area.code.equalsIgnoreCase(code)) {
                return area;
            }
        }
        throw new IllegalArgumentException("未知下注区域: " + code);
    }
}
