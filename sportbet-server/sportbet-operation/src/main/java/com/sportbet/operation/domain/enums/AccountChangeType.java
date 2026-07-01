package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum AccountChangeType {

    RECHARGE("RECHARGE", "充值"),
    WITHDRAW("WITHDRAW", "提现"),
    MANUAL_IN("MANUAL_IN", "人工加款"),
    MANUAL_OUT("MANUAL_OUT", "人工扣款"),
    SPORT_BET("SPORT_BET", "体育投注"),
    SPORT_PAYOUT("SPORT_PAYOUT", "体育派奖"),
    LOTTERY_BET("LOTTERY_BET", "彩票投注"),
    LOTTERY_PAYOUT("LOTTERY_PAYOUT", "彩票派奖"),
    ACTIVITY_REWARD("ACTIVITY_REWARD", "活动奖励"),
    REBATE("REBATE", "返水发放"),
    COMMISSION("COMMISSION", "佣金发放"),
    REFERRAL_REWARD("REFERRAL_REWARD", "推荐奖励"),
    CHECKIN_REWARD("CHECKIN_REWARD", "签到奖励"),
    TASK_REWARD("TASK_REWARD", "任务奖励"),
    THIRD_IN("THIRD_IN", "三方转入"),
    THIRD_OUT("THIRD_OUT", "三方转出"),
    THIRD_PAYOUT("THIRD_PAYOUT", "三方派奖"),
    SYSTEM_ADJUST("SYSTEM_ADJUST", "系统调整");

    private final String code;
    private final String label;

    AccountChangeType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (AccountChangeType type : values()) {
            if (type.code.equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}
