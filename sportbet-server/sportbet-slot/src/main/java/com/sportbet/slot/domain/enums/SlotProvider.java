package com.sportbet.slot.domain.enums;

import lombok.Getter;

@Getter
public enum SlotProvider {

    PG_SOFT("PG_SOFT", "PG Soft"),
    PRAGMATIC("PRAGMATIC", "Pragmatic Play"),
    JDB("JDB", "JDB"),
    CQ9("CQ9", "CQ9");

    private final String code;
    private final String desc;

    SlotProvider(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
