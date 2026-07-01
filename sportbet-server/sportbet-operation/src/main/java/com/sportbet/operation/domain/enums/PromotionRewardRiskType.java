package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum PromotionRewardRiskType {

    SAME_IP("SAME_IP", "同IP关联"),
    SAME_DEVICE("SAME_DEVICE", "同设备关联"),
    SAME_BANK("SAME_BANK", "同银行卡关联"),
    SAME_REALNAME("SAME_REALNAME", "同实名关联");

    private final String code;
    private final String label;

    PromotionRewardRiskType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (PromotionRewardRiskType type : values()) {
            if (type.code.equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}
