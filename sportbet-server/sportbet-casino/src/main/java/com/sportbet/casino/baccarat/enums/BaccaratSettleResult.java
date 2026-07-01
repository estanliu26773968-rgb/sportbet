package com.sportbet.casino.baccarat.enums;

import lombok.Getter;

@Getter
public enum BaccaratSettleResult {

    WIN("WIN", "赢"),
    LOSE("LOSE", "输"),
    PUSH("PUSH", "和局退还");

    private final String code;
    private final String desc;

    BaccaratSettleResult(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BaccaratSettleResult fromCode(String code) {
        for (BaccaratSettleResult result : values()) {
            if (result.code.equalsIgnoreCase(code)) {
                return result;
            }
        }
        throw new IllegalArgumentException("未知结算结果: " + code);
    }
}
