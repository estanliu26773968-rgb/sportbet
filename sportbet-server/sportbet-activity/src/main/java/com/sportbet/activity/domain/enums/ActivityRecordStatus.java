package com.sportbet.activity.domain.enums;

import lombok.Getter;

@Getter
public enum ActivityRecordStatus {

    IN_PROGRESS(0, "进行中"),
    ELIGIBLE(1, "已达标"),
    REWARDED(2, "已发放"),
    NOT_ELIGIBLE(3, "未达标");

    private final int code;
    private final String desc;

    ActivityRecordStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
