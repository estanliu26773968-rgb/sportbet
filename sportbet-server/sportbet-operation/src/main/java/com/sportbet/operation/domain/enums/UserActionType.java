package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum UserActionType {

    LOGIN("LOGIN", "登录"),
    LOGOUT("LOGOUT", "退出"),
    RECHARGE_APPLY("RECHARGE_APPLY", "充值申请"),
    WITHDRAW_APPLY("WITHDRAW_APPLY", "提现申请"),
    BET("BET", "投注"),
    CLAIM_REWARD("CLAIM_REWARD", "领取奖励"),
    TRANSFER("TRANSFER", "转账"),
    CHANGE_PASSWORD("CHANGE_PASSWORD", "修改密码"),
    BIND_BANK("BIND_BANK", "绑定银行卡"),
    KYC("KYC", "实名认证");

    private final String code;
    private final String label;

    UserActionType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (UserActionType type : values()) {
            if (type.code.equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}
