package com.sportbet.sportsbook.simulator;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory idempotency guard per match — prevents duplicate kickoff / finish / settle.
 */
@Getter
public class MatchScheduleTrack {

    private final AtomicReference<MatchSchedulerPhase> phase = new AtomicReference<>(MatchSchedulerPhase.NOT_STARTED);
    private final AtomicBoolean kickoffAttempted = new AtomicBoolean(false);
    private final AtomicBoolean finishAttempted = new AtomicBoolean(false);
    private final AtomicBoolean settleAttempted = new AtomicBoolean(false);
    private volatile LocalDateTime liveStartedAt;
    private volatile LocalDateTime lastLiveTickAt;
    private volatile LocalDateTime finishedAt;
    private volatile LocalDateTime settledAt;

    void markLiveStarted(LocalDateTime at) {
        liveStartedAt = at;
        lastLiveTickAt = at;
        phase.set(MatchSchedulerPhase.LIVE);
    }

    void markLiveTick(LocalDateTime at) {
        lastLiveTickAt = at;
    }

    void markFinished(LocalDateTime at) {
        finishedAt = at;
        phase.set(MatchSchedulerPhase.FINISHED);
    }

    void markSettled(LocalDateTime at) {
        settledAt = at;
        phase.set(MatchSchedulerPhase.SETTLED);
    }

    MatchSchedulerPhase currentPhase() {
        return phase.get();
    }

    void reset() {
        kickoffAttempted.set(false);
        finishAttempted.set(false);
        settleAttempted.set(false);
        liveStartedAt = null;
        lastLiveTickAt = null;
        finishedAt = null;
        settledAt = null;
        phase.set(MatchSchedulerPhase.NOT_STARTED);
    }
}
