package com.sportbet.crypto.domain.enums;

import lombok.Getter;

@Getter
public enum ChainType {

    TRC20("TRC20", "USDT-TRC20", 20),
    ERC20("ERC20", "USDT-ERC20", 12),
    BEP20("BEP20", "USDT-BEP20", 15);

    private final String code;
    private final String desc;
    private final int defaultConfirmations;

    ChainType(String code, String desc, int defaultConfirmations) {
        this.code = code;
        this.desc = desc;
        this.defaultConfirmations = defaultConfirmations;
    }

    public static ChainType fromCode(String code) {
        for (ChainType chain : values()) {
            if (chain.code.equalsIgnoreCase(code)) {
                return chain;
            }
        }
        throw new IllegalArgumentException("不支持的链类型: " + code);
    }
}
