package com.sportbet.activity.domain.enums;

import lombok.Getter;

@Getter
public enum ActivityType {

    FIRST_DEPOSIT("FIRST_DEPOSIT", "首充活动"),
    DAILY_CHECKIN("DAILY_CHECKIN", "每日签到"),
    DEPOSIT_CASHBACK("DEPOSIT_CASHBACK", "充值返利"),
    TURNOVER_BONUS("TURNOVER_BONUS", "流水活动"),
    INVITE_REWARD("INVITE_REWARD", "邀请奖励");

    private final String code;
    private final String desc;

    ActivityType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ActivityType fromCode(String code) {
        for (ActivityType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的活动类型: " + code);
    }
}
