package com.sportbet.activity.domain.enums;

import lombok.Getter;

@Getter
public enum RewardStatus {

    PENDING(0, "待入账"),
    SETTLED(1, "已入账"),
    LOCKED(2, "冻结中"),
    CANCELLED(3, "已取消");

    private final int code;
    private final String desc;

    RewardStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
