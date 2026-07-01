package com.sportbet.casino.baccarat.enums;

import lombok.Getter;

@Getter
public enum BaccaratOrderStatus {

    PENDING(0, "PENDING", "待确认"),
    FROZEN(1, "FROZEN", "已冻结"),
    SETTLED(2, "SETTLED", "已结算"),
    CANCELLED(3, "CANCELLED", "已取消");

    private final int code;
    private final String name;
    private final String desc;

    BaccaratOrderStatus(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static BaccaratOrderStatus fromCode(int code) {
        for (BaccaratOrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }

    public static String resolveDisplayStatus(int statusCode, String settleResult) {
        BaccaratOrderStatus status = fromCode(statusCode);
        if (status == SETTLED && settleResult != null) {
            return settleResult;
        }
        return status.getName();
    }
}
