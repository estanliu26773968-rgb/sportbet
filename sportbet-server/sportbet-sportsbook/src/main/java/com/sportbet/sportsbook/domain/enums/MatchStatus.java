package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum MatchStatus {

    NOT_STARTED(0, "NOT_STARTED", "未开始"),
    LIVE(1, "LIVE", "进行中"),
    FINISHED(2, "FINISHED", "已结束"),
    CANCELLED(3, "CANCELLED", "已取消"),
    POSTPONED(4, "POSTPONED", "已推迟");

    private final int code;
    private final String name;
    private final String desc;

    MatchStatus(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static MatchStatus fromCode(int code) {
        for (MatchStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return NOT_STARTED;
    }

    public static MatchStatus fromName(String name) {
        for (MatchStatus status : values()) {
            if (status.name.equalsIgnoreCase(name)) {
                return status;
            }
        }
        throw new IllegalArgumentException("不支持的赛事状态: " + name);
    }
}
