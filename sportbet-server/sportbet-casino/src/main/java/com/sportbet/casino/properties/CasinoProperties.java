package com.sportbet.casino.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sportbet.casino")
public class CasinoProperties {

    private String apiKey = "sportbet-casino-result-secret";
    private int sessionExpireMinutes = 120;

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
}
