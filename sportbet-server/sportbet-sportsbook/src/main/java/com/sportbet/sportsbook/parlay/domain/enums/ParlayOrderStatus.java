package com.sportbet.sportsbook.parlay.domain.enums;

import lombok.Getter;

@Getter
public enum ParlayOrderStatus {

    PENDING("PENDING", "待确认"),
    ACCEPTED("ACCEPTED", "已受理"),
    SETTLED("SETTLED", "已结算"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    ParlayOrderStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ParlayOrderStatus fromCode(String code) {
        for (ParlayOrderStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        return PENDING;
    }
}
