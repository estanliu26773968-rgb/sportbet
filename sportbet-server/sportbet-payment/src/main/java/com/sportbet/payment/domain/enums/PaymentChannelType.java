package com.sportbet.payment.domain.enums;

import lombok.Getter;

@Getter
public enum PaymentChannelType {

    BANK("BANK", "银行卡"),
    ALIPAY("ALIPAY", "支付宝"),
    WECHAT("WECHAT", "微信支付"),
    LOCAL("LOCAL", "本地支付");

    private final String code;
    private final String desc;

    PaymentChannelType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PaymentChannelType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (PaymentChannelType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }
}
