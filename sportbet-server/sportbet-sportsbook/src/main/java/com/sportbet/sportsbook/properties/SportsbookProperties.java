package com.sportbet.sportsbook.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.sportsbook")
public class SportsbookProperties {

    private String apiKey = "sportbet-sportsbook-result-secret";
    private BigDecimal minStake = new BigDecimal("10.0000");
    private BigDecimal maxStake = new BigDecimal("50000.0000");
    private int maxParlayCount = 10;
    private boolean devDataSeedEnabled = true;
    private boolean simulatorEnabled = true;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public BigDecimal getMinStake() {
        return minStake;
    }

    public void setMinStake(BigDecimal minStake) {
        this.minStake = minStake;
    }

    public BigDecimal getMaxStake() {
        return maxStake;
    }

    public void setMaxStake(BigDecimal maxStake) {
        this.maxStake = maxStake;
    }

    public int getMaxParlayCount() {
        return maxParlayCount;
    }

    public void setMaxParlayCount(int maxParlayCount) {
        this.maxParlayCount = maxParlayCount;
    }

    public boolean isDevDataSeedEnabled() {
        return devDataSeedEnabled;
    }

    public void setDevDataSeedEnabled(boolean devDataSeedEnabled) {
        this.devDataSeedEnabled = devDataSeedEnabled;
    }

    public boolean isSimulatorEnabled() {
        return simulatorEnabled;
    }

    public void setSimulatorEnabled(boolean simulatorEnabled) {
        this.simulatorEnabled = simulatorEnabled;
    }
}
