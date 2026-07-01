package com.sportbet.slot.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "sportbet.slot")
public class SlotProperties {

    private String apiKey = "sportbet-slot-result-secret";
    private int sessionExpireMinutes = 120;
    private Long defaultProviderId = 30001L;
    private boolean reelDebugMode = false;
    private BigDecimal reelMinBet = new BigDecimal("1.00");
    private BigDecimal reelMaxBet = new BigDecimal("10000.00");

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public int getSessionExpireMinutes() {
        return sessionExpireMinutes;
    }

    public void setSessionExpireMinutes(int sessionExpireMinutes) {
        this.sessionExpireMinutes = sessionExpireMinutes;
    }

    public Long getDefaultProviderId() {
        return defaultProviderId;
    }

    public void setDefaultProviderId(Long defaultProviderId) {
        this.defaultProviderId = defaultProviderId;
    }

    public boolean isReelDebugMode() {
        return reelDebugMode;
    }

    public void setReelDebugMode(boolean reelDebugMode) {
        this.reelDebugMode = reelDebugMode;
    }

    public BigDecimal getReelMinBet() {
        return reelMinBet;
    }

    public void setReelMinBet(BigDecimal reelMinBet) {
        this.reelMinBet = reelMinBet;
    }

    public BigDecimal getReelMaxBet() {
        return reelMaxBet;
    }

    public void setReelMaxBet(BigDecimal reelMaxBet) {
        this.reelMaxBet = reelMaxBet;
    }
}
