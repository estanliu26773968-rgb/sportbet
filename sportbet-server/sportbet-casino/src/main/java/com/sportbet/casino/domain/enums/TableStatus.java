package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum TableStatus {

    MAINTENANCE(0, "CLOSED", "维护中"),
    OPEN(1, "OPEN", "开放"),
    CLOSED(2, "CLOSED", "封盘");

    private final int code;
    private final String name;
    private final String desc;

    TableStatus(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static TableStatus fromCode(int code) {
        for (TableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return MAINTENANCE;
    }
}
