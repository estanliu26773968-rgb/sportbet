package com.sportbet.casino.blackjack.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.blackjack")
public class BlackjackProperties {

    private int deckCount = 6;
    private boolean debugMode = false;
    private BigDecimal minBet = new BigDecimal("10.00");
    private BigDecimal maxBet = new BigDecimal("5000.00");
    private BigDecimal blackjackPayoutRatio = new BigDecimal("1.5");

    public int getDeckCount() {
        return deckCount;
    }

    public void setDeckCount(int deckCount) {
        this.deckCount = deckCount;
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public void setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
    }

    public BigDecimal getMinBet() {
        return minBet;
    }

    public void setMinBet(BigDecimal minBet) {
        this.minBet = minBet;
    }

    public BigDecimal getMaxBet() {
        return maxBet;
    }

    public void setMaxBet(BigDecimal maxBet) {
        this.maxBet = maxBet;
    }

    public BigDecimal getBlackjackPayoutRatio() {
        return blackjackPayoutRatio;
    }

    public void setBlackjackPayoutRatio(BigDecimal blackjackPayoutRatio) {
        this.blackjackPayoutRatio = blackjackPayoutRatio;
    }
}
