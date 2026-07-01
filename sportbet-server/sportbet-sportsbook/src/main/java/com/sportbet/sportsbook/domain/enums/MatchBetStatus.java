package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum MatchBetStatus {

    OPEN(0, "可投注"),
    CLOSED(1, "封盘");

    private final int code;
    private final String desc;

    MatchBetStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
