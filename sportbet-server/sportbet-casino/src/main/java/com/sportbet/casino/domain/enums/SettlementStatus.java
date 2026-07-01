package com.sportbet.casino.domain.enums;

import lombok.Getter;

@Getter
public enum SettlementStatus {

    PENDING(0, "待结算"),
    SETTLED(1, "已结算"),
    FAILED(2, "失败");

    private final int code;
    private final String desc;

    SettlementStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
