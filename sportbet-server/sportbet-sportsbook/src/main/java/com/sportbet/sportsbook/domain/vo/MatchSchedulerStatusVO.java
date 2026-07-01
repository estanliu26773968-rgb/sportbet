package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MatchSchedulerStatusVO {

    private boolean autoSchedulerRunning;
    private boolean enableAutoScheduler;
    private int tickIntervalSeconds;
    private int matchDurationMinutes;
    private List<MatchSchedulerTrackVO> tracks;
}
