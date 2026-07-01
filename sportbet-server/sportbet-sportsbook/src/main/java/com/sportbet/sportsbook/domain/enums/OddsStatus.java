package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum OddsStatus {

    OPEN(0, "开放"),
    SUSPENDED(1, "暂停"),
    CLOSED(2, "关闭");

    private final int code;
    private final String desc;

    OddsStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
