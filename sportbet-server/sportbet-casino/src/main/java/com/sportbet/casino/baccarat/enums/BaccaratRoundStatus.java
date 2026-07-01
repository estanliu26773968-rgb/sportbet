package com.sportbet.casino.baccarat.enums;

import lombok.Getter;

@Getter
public enum BaccaratRoundStatus {

    BETTING("BETTING", "下注中"),
    CLOSING("CLOSING", "封盘中"),
    DEALING("DEALING", "发牌中"),
    SETTLING("SETTLING", "结算中"),
    COMPLETE("COMPLETE", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    BaccaratRoundStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BaccaratRoundStatus fromCode(String code) {
        for (BaccaratRoundStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知局状态: " + code);
    }
}
