package com.sportbet.crypto.domain.enums;

import lombok.Getter;

@Getter
public enum BlockchainTxStatus {

    PENDING(0, "待确认"),
    CONFIRMED(1, "已确认"),
    FAILED(2, "失败");

    private final int code;
    private final String desc;

    BlockchainTxStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
