package com.sportbet.slot.reel.domain.enums;

import lombok.Getter;

@Getter
public enum SlotOrderStatus {

    PENDING("PENDING", "待结算"),
    SETTLED("SETTLED", "已结算"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    SlotOrderStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
