package com.sportbet.sportsbook.domain.enums;

import lombok.Getter;

@Getter
public enum BetOrderStatus {

    PENDING(0, "PENDING", "待确认"),
    FROZEN(1, "FROZEN", "已冻结"),
    SETTLED(2, "SETTLED", "已结算"),
    CANCELLED(3, "CANCELLED", "已取消");

    private final int code;
    private final String name;
    private final String desc;

    BetOrderStatus(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static BetOrderStatus fromCode(int code) {
        for (BetOrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }

    public static String resolveDisplayStatus(int statusCode, String settleResult) {
        BetOrderStatus status = fromCode(statusCode);
        if (status == SETTLED && settleResult != null) {
            if ("WIN".equalsIgnoreCase(settleResult)) {
                return "WIN";
            }
            if ("LOSE".equalsIgnoreCase(settleResult)) {
                return "LOSE";
            }
        }
        return status.getName();
    }
}
