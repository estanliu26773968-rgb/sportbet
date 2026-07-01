package com.sportbet.lottery.domain.enums;

import lombok.Getter;

@Getter
public enum ChaseStatus {

    ACTIVE(0, "进行中"),
    COMPLETED(1, "已完成"),
    CANCELLED(2, "已取消"),
    WIN_STOPPED(3, "中奖停止");

    private final int code;
    private final String desc;

    ChaseStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ChaseStatus fromCode(int code) {
        for (ChaseStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return ACTIVE;
    }
}
