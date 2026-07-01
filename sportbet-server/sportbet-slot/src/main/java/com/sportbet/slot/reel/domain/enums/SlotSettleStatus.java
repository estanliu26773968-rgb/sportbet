package com.sportbet.slot.reel.domain.enums;

import lombok.Getter;

@Getter
public enum SlotSettleStatus {

    WIN("WIN", "中奖"),
    LOSE("LOSE", "未中奖");

    private final String code;
    private final String desc;

    SlotSettleStatus(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
