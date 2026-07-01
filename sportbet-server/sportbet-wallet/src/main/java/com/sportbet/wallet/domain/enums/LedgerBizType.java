package com.sportbet.wallet.domain.enums;

import lombok.Getter;

@Getter
public enum LedgerBizType {

    RECHARGE("RECHARGE", "法币充值"),
    WITHDRAW("WITHDRAW", "法币提现"),
    SPORT_BET("SPORT_BET", "体育下注冻结"),
    SPORT_SETTLE("SPORT_SETTLE", "体育结算派彩"),
    CASINO_BET("CASINO_BET", "真人下注冻结"),
    CASINO_SETTLE("CASINO_SETTLE", "真人结算派彩"),
    SLOT_SPIN("SLOT_SPIN", "老虎机Spin扣款"),
    SLOT_REWARD("SLOT_REWARD", "老虎机中奖派彩"),
    LOTTERY_BET("LOTTERY_BET", "彩票下注扣款"),
    LOTTERY_REWARD("LOTTERY_REWARD", "彩票派奖"),
    ACTIVITY_REWARD("ACTIVITY_REWARD", "活动奖励"),
    VIP_REWARD("VIP_REWARD", "VIP礼金"),
    AGENT_COMMISSION("AGENT_COMMISSION", "代理佣金"),
    USDT_RECHARGE("USDT_RECHARGE", "USDT充值"),
    USDT_WITHDRAW("USDT_WITHDRAW", "USDT提现"),
    MANUAL_ADJUST("MANUAL_ADJUST", "人工调账");

    private final String code;
    private final String desc;

    LedgerBizType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
