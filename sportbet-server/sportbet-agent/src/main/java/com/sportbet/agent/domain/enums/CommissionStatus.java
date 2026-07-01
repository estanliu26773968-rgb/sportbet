package com.sportbet.agent.domain.enums;

import lombok.Getter;

@Getter
public enum CommissionStatus {

    PENDING(0, "待结算"),
    SETTLED(1, "已结算");

    private final int code;
    private final String desc;

    CommissionStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
