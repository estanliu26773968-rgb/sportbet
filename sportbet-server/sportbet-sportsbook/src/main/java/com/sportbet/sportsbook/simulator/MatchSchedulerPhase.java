package com.sportbet.sportsbook.simulator;

/**
 * Scheduler lifecycle phase (extends DB match status with SETTLED tracking).
 */
public enum MatchSchedulerPhase {

    NOT_STARTED,
    LIVE,
    FINISHED,
    SETTLED;

    public boolean isAtLeast(MatchSchedulerPhase other) {
        return this.ordinal() >= other.ordinal();
    }
}
