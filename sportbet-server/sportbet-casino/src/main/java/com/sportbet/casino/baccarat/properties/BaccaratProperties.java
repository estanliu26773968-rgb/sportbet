package com.sportbet.casino.baccarat.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sportbet.baccarat")
public class BaccaratProperties {

    private boolean enabled = true;
    private int betSeconds = 25;
    private int speedBetSeconds = 15;
    private int closingSeconds = 2;
    private int completeSeconds = 3;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getBetSeconds() {
        return betSeconds;
    }

    public void setBetSeconds(int betSeconds) {
        this.betSeconds = betSeconds;
    }

    public int getSpeedBetSeconds() {
        return speedBetSeconds;
    }

    public void setSpeedBetSeconds(int speedBetSeconds) {
        this.speedBetSeconds = speedBetSeconds;
    }

    public int getClosingSeconds() {
        return closingSeconds;
    }

    public void setClosingSeconds(int closingSeconds) {
        this.closingSeconds = closingSeconds;
    }

    public int getCompleteSeconds() {
        return completeSeconds;
    }

    public void setCompleteSeconds(int completeSeconds) {
        this.completeSeconds = completeSeconds;
    }
}
