package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum GameType {

    BACCARAT("BACCARAT", "百家乐");

    private final String code;
    private final String desc;

    GameType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
