package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum RewardIssueType {

    REFERRAL("REFERRAL", "推荐奖励"),
    PROMOTION_REWARD("PROMOTION_REWARD", "推荐鼓励金"),
    ACTIVITY("ACTIVITY", "活动奖励"),
    REBATE("REBATE", "返水奖励"),
    CHECKIN("CHECKIN", "签到奖励"),
    COMMISSION("COMMISSION", "佣金奖励");

    private final String code;
    private final String label;

    RewardIssueType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (RewardIssueType type : values()) {
            if (type.code.equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}
