package com.sportbet.slot.reel.domain.enums;

import lombok.Getter;

@Getter
public enum SlotSymbolType {

    NORMAL("NORMAL"),
    WILD("WILD"),
    SCATTER("SCATTER");

    private final String code;

    SlotSymbolType(String code) {
        this.code = code;
    }

    public static SlotSymbolType fromCode(String code) {
        for (SlotSymbolType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return NORMAL;
    }
}
