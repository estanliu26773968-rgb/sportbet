package com.sportbet.sportsbook.simulator;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchScheduleRegistry {

    private final Map<Long, MatchScheduleTrack> tracks = new ConcurrentHashMap<>();

    public MatchScheduleTrack trackOf(Long matchId) {
        return tracks.computeIfAbsent(matchId, id -> new MatchScheduleTrack());
    }

    public void reset(Long matchId) {
        tracks.computeIfAbsent(matchId, id -> new MatchScheduleTrack()).reset();
    }

    public Map<Long, MatchScheduleTrack> snapshot() {
        return Map.copyOf(tracks);
    }
}
