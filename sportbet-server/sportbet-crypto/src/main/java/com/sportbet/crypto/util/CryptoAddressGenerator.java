package com.sportbet.crypto.util;

import com.sportbet.crypto.domain.enums.ChainType;

public final class CryptoAddressGenerator {

    private CryptoAddressGenerator() {
    }

    public static String generate(Long userId, ChainType chainType, long sequence) {
        String suffix = String.format("%08d", Math.abs((userId * 31 + sequence) % 100000000));
        return switch (chainType) {
            case TRC20 -> "T" + suffix + "USDT" + userId;
            case ERC20 -> "0x" + suffix + "usdt" + userId;
            case BEP20 -> "0x" + suffix + "bsc" + userId;
        };
    }
}
