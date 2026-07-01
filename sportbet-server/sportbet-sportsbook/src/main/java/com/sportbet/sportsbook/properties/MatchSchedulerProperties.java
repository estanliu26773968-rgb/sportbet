package com.sportbet.sportsbook.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sportbet.sportsbook.scheduler")
public class MatchSchedulerProperties {

    /** Master switch for background auto-scheduling loop. */
    private boolean enableAutoScheduler = false;

    /** Live tick interval (score + odds) in seconds. */
    private int tickIntervalSeconds = 5;

    /** Wall-clock minutes from kickoff until auto-finish. */
    private int matchDurationMinutes = 90;

    public boolean isEnableAutoScheduler() {
        return enableAutoScheduler;
    }

    public void setEnableAutoScheduler(boolean enableAutoScheduler) {
        this.enableAutoScheduler = enableAutoScheduler;
    }

    public int getTickIntervalSeconds() {
        return tickIntervalSeconds;
    }

    public void setTickIntervalSeconds(int tickIntervalSeconds) {
        this.tickIntervalSeconds = tickIntervalSeconds;
    }

    public int getMatchDurationMinutes() {
        return matchDurationMinutes;
    }

    public void setMatchDurationMinutes(int matchDurationMinutes) {
        this.matchDurationMinutes = matchDurationMinutes;
    }
}
