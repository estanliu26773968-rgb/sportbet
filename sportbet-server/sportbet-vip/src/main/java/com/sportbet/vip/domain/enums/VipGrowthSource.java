package com.sportbet.vip.domain.enums;

import lombok.Getter;

@Getter
public enum VipGrowthSource {
    RECHARGE("RECHARGE", "充值"),
    BET("BET", "投注"),
    VALID_BET("VALID_BET", "有效投注"),
    ACTIVITY("ACTIVITY", "活动奖励"),
    MANUAL("MANUAL", "人工调整"),
    SPORT_SETTLED("SPORT_SETTLED", "体育有效投注"),
    LOTTERY_VALID("LOTTERY_VALID", "彩票有效投注"),
    LIVE_VALID("LIVE_VALID", "真人有效投注"),
    DAILY_STAT("DAILY_STAT", "日统计"),
    RETENTION("RETENTION", "保级调整");

    private final String code;
    private final String label;

    VipGrowthSource(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (VipGrowthSource source : values()) {
            if (source.code.equals(code)) {
                return source.label;
            }
        }
        return code;
    }
}
