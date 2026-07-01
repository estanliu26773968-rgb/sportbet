package com.sportbet.activity.domain.enums;

import lombok.Getter;

@Getter
public enum ActivityStatus {

    DRAFT(0, "草稿"),
    ACTIVE(1, "进行中"),
    ENDED(2, "已结束"),
    CLOSED(3, "已关闭");

    private final int code;
    private final String desc;

    ActivityStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ActivityStatus fromCode(int code) {
        for (ActivityStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return DRAFT;
    }
}
