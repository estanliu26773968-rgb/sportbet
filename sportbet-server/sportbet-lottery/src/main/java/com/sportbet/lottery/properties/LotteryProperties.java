package com.sportbet.lottery.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.lottery")
public class LotteryProperties {

    private String apiKey = "sportbet-lottery-result-secret";
    private boolean stopOnWin = true;
    private BigDecimal pricePerBet = new BigDecimal("2.0000");
    private int maxMultiple = 99;
    private int maxChasePeriods = 50;
    private int maxCompoundLines = 500;
    private boolean devDataSeedEnabled = true;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public boolean isStopOnWin() {
        return stopOnWin;
    }

    public void setStopOnWin(boolean stopOnWin) {
        this.stopOnWin = stopOnWin;
    }

    public BigDecimal getPricePerBet() {
        return pricePerBet;
    }

    public void setPricePerBet(BigDecimal pricePerBet) {
        this.pricePerBet = pricePerBet;
    }

    public int getMaxMultiple() {
        return maxMultiple;
    }

    public void setMaxMultiple(int maxMultiple) {
        this.maxMultiple = maxMultiple;
    }

    public int getMaxChasePeriods() {
        return maxChasePeriods;
    }

    public void setMaxChasePeriods(int maxChasePeriods) {
        this.maxChasePeriods = maxChasePeriods;
    }

    public int getMaxCompoundLines() {
        return maxCompoundLines;
    }

    public void setMaxCompoundLines(int maxCompoundLines) {
        this.maxCompoundLines = maxCompoundLines;
    }

    public boolean isDevDataSeedEnabled() {
        return devDataSeedEnabled;
    }

    public void setDevDataSeedEnabled(boolean devDataSeedEnabled) {
        this.devDataSeedEnabled = devDataSeedEnabled;
    }
}
