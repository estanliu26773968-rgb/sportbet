package com.sportbet.common.enums;

import lombok.Getter;

@Getter
public enum ResultCodeEnum {

    SUCCESS(0, "success"),
    PARAM_ERROR(1001, "参数校验失败"),
    CAPTCHA_ERROR(1002, "验证码错误"),
    UNAUTHORIZED(2001, "未登录或Token过期"),
    FORBIDDEN(2002, "无权限"),
    ACCOUNT_FROZEN(2003, "账号已冻结"),
    USER_NOT_FOUND(2004, "用户不存在"),
    USERNAME_EXISTS(2005, "用户名已存在"),
    PASSWORD_ERROR(2006, "密码错误"),
    ACCOUNT_LOCKED(2007, "账号已锁定"),
    TOKEN_INVALID(2008, "Token无效或已失效"),
    BALANCE_NOT_ENOUGH(3001, "余额不足"),
    ORDER_NOT_FOUND(3002, "订单不存在"),
    ORDER_STATUS_ERROR(3003, "订单状态异常"),
    DUPLICATE_OPERATION(3004, "重复操作"),
    ODDS_CHANGED(4001, "赔率已变化"),
    MATCH_CLOSED(4002, "赛事已封盘"),
    BET_LIMIT_EXCEEDED(4003, "超过投注限额"),
    TABLE_CLOSED(4004, "桌台已封盘或维护"),
    ROUND_NO_ERROR(4005, "局号异常"),
    AREA_LIMIT_EXCEEDED(4006, "超过区域限红"),
    SESSION_EXPIRED(4007, "Session已过期"),
    GAME_OFFLINE(4008, "游戏已下架"),
    FREE_SPIN_NOT_ENOUGH(4009, "免费旋转次数不足"),
    JACKPOT_UNAVAILABLE(4010, "奖池不可用"),
    BALANCE_CHECK_PENDING(4011, "余额校验中，请稍后重试"),
    BET_REJECTED(4012, "投注被拒绝，请稍后重试"),
    PAYMENT_CHANNEL_ERROR(5001, "支付渠道异常"),
    SIGN_VERIFY_FAILED(5002, "验签失败"),
    KYC_NOT_PASSED(5003, "KYC未通过"),
    PROVIDER_UNAVAILABLE(5004, "游戏厂商不可用"),
    PROVIDER_TIMEOUT(5005, "游戏厂商超时"),
    SYSTEM_BUSY(9001, "系统繁忙"),
    SYSTEM_ERROR(9999, "系统内部错误");

    private final int code;
    private final String message;

    ResultCodeEnum(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
