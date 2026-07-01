package com.sportbet.casino.blackjack.engine;

import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class BlackjackBetValidator {

    private final BlackjackProperties properties;

    public BlackjackBetValidator(BlackjackProperties properties) {
        this.properties = properties;
    }

    public void validateBetAmount(BigDecimal betAmount) {
        if (betAmount == null || betAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bet amount must be positive");
        }
        if (betAmount.compareTo(properties.getMinBet()) < 0) {
            throw new IllegalArgumentException("Bet below table minimum");
        }
        if (betAmount.compareTo(properties.getMaxBet()) > 0) {
            throw new IllegalArgumentException("Bet above table maximum");
        }
    }

    public Long resolveDebugSeed(Long debugSeed) {
        if (debugSeed == null) {
            return null;
        }
        if (!properties.isDebugMode()) {
            throw new IllegalArgumentException("Debug mode is disabled");
        }
        return debugSeed;
    }
}
