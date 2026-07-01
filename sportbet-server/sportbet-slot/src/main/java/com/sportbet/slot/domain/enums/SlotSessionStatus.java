package com.sportbet.slot.domain.enums;

import lombok.Getter;

@Getter
public enum SlotSessionStatus {

    CREATING(0, "创建中"),
    ACTIVE(1, "进行中"),
    ENDED(2, "已结束"),
    EXPIRED(3, "已过期");

    private final int code;
    private final String desc;

    SlotSessionStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
