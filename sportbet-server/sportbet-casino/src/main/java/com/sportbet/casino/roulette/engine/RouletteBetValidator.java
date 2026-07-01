package com.sportbet.casino.roulette.engine;

import com.sportbet.casino.roulette.domain.enums.RlBetType;
import com.sportbet.casino.roulette.engine.model.RlBetLine;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class RouletteBetValidator {

    private final RouletteProperties properties;

    public RouletteBetValidator(RouletteProperties properties) {
        this.properties = properties;
    }

    public void validateBets(List<RlBetLine> bets) {
        if (bets == null || bets.isEmpty()) {
            throw new IllegalArgumentException("At least one bet is required");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (RlBetLine bet : bets) {
            validateLine(bet);
            total = total.add(bet.getAmount());
        }
        if (total.compareTo(properties.getMinBet()) < 0) {
            throw new IllegalArgumentException("Total bet below table minimum");
        }
        if (total.compareTo(properties.getMaxBet()) > 0) {
            throw new IllegalArgumentException("Total bet above table maximum");
        }
    }

    public void validateLine(RlBetLine bet) {
        if (bet.getBetType() == null) {
            throw new IllegalArgumentException("Bet type required");
        }
        if (bet.getAmount() == null || bet.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bet amount must be positive");
        }
        if (bet.getBetType() == RlBetType.STRAIGHT) {
            if (bet.getBetNumber() == null) {
                throw new IllegalArgumentException("Straight bet requires number");
            }
            if (bet.getBetNumber() < 0 || bet.getBetNumber() > properties.getMaxNumber()) {
                throw new IllegalArgumentException("Straight number out of range");
            }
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
