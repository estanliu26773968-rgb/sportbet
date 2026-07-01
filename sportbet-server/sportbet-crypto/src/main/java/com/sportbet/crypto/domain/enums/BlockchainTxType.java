package com.sportbet.crypto.domain.enums;

import lombok.Getter;

@Getter
public enum BlockchainTxType {

    RECHARGE("RECHARGE", "充值"),
    WITHDRAW("WITHDRAW", "提现");

    private final String code;
    private final String desc;

    BlockchainTxType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
