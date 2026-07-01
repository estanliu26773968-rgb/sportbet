package com.sportbet.lottery.domain.enums;

import lombok.Getter;

@Getter
public enum OrderStatus {

    PENDING(0, "待确认"),
    LOSE(1, "未中奖"),
    WIN(2, "已中奖"),
    SETTLED(3, "已派奖"),
    CANCELLED(4, "已取消"),
    FROZEN(5, "待开奖");

    private final int code;
    private final String desc;

    OrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static OrderStatus fromCode(int code) {
        for (OrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return PENDING;
    }
}
