package com.sportbet.slot.domain.enums;

import lombok.Getter;

import java.math.BigDecimal;

@Getter
public enum SpinStatus {

    PENDING(0, "PENDING", "处理中"),
    SETTLED(1, "SETTLED", "已结算"),
    FAILED(2, "FAILED", "失败");

    private final int code;
    private final String name;
    private final String desc;

    SpinStatus(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static SpinStatus fromCode(int code) {
        for (SpinStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }

    public static String resolveDisplayStatus(int statusCode, BigDecimal winAmount) {
        if (statusCode == SETTLED.code) {
            if (winAmount != null && winAmount.compareTo(BigDecimal.ZERO) > 0) {
                return "WIN";
            }
            return "LOSE";
        }
        if (statusCode == PENDING.code) {
            return "FROZEN";
        }
        return fromCode(statusCode).getName();
    }
}
