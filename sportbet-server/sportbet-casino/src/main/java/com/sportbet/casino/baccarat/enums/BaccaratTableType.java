package com.sportbet.casino.baccarat.enums;

import lombok.Getter;

@Getter
public enum BaccaratTableType {

    CLASSIC("CLASSIC", "经典百家乐"),
    SPEED("SPEED", "极速百家乐"),
    FLAGSHIP("FLAGSHIP", "旗舰厅");

    private final String code;
    private final String desc;

    BaccaratTableType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BaccaratTableType fromCode(String code) {
        for (BaccaratTableType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知桌台类型: " + code);
    }
}
