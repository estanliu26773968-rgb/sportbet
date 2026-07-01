package com.sportbet.message.domain.enums;

import lombok.Getter;

@Getter
public enum MessageTypeEnum {
    SYSTEM("系统公告"),
    FINANCE("资金通知"),
    BET("投注通知"),
    PROMOTION("活动通知"),
    AGENT("佣金通知"),
    VIP("VIP通知"),
    RISK("风控通知");

    private final String label;

    MessageTypeEnum(String label) {
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) return "";
        for (MessageTypeEnum e : values()) {
            if (e.name().equals(code)) return e.label;
        }
        return code;
    }
}
