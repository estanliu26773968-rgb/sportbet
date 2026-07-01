package com.sportbet.sportsbook.simulator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorFinishDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorScoreDTO;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.vo.MatchSchedulerStatusVO;
import com.sportbet.sportsbook.domain.vo.MatchSchedulerTrackVO;
import com.sportbet.sportsbook.domain.vo.MatchSimulatorStateVO;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.properties.MatchSchedulerProperties;
import com.sportbet.sportsbook.service.SportsbookService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Background match lifecycle scheduler: NOT_STARTED → LIVE → FINISHED → SETTLED.
 * Delegates all DB mutations to {@link MatchSimulatorService} (same data source).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "sportbet.sportsbook.simulator-enabled", havingValue = "true", matchIfMissing = true)
public class MatchScheduler {

    private final MatchInfoMapper matchInfoMapper;
    private final BetOrderMapper betOrderMapper;
    private final MatchSimulatorService matchSimulatorService;
    private final SportsbookService sportsbookService;
    private final MatchSchedulerProperties schedulerProperties;
    private final MatchScheduleRegistry scheduleRegistry;

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "match-scheduler");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean autoRunning = new AtomicBoolean(false);
    private volatile ScheduledFuture<?> scheduledFuture;

    public MatchScheduler(MatchInfoMapper matchInfoMapper,
                          BetOrderMapper betOrderMapper,
                          MatchSimulatorService matchSimulatorService,
                          SportsbookService sportsbookService,
                          MatchSchedulerProperties schedulerProperties,
                          MatchScheduleRegistry scheduleRegistry) {
        this.matchInfoMapper = matchInfoMapper;
        this.betOrderMapper = betOrderMapper;
        this.matchSimulatorService = matchSimulatorService;
        this.sportsbookService = sportsbookService;
        this.schedulerProperties = schedulerProperties;
        this.scheduleRegistry = scheduleRegistry;
    }

    @PostConstruct
    void init() {
        if (schedulerProperties.isEnableAutoScheduler()) {
            startAutoScheduler();
        }
    }

    @PreDestroy
    void destroy() {
        stopAutoScheduler();
        executor.shutdown();
    }

    public synchronized void startAutoScheduler() {
        if (autoRunning.get()) {
            return;
        }
        long interval = Math.max(1, schedulerProperties.getTickIntervalSeconds());
        scheduledFuture = executor.scheduleWithFixedDelay(
                this::tickSafely, interval, interval, TimeUnit.SECONDS);
        autoRunning.set(true);
        log.info("Match scheduler started: interval={}s, duration={}min",
                interval, schedulerProperties.getMatchDurationMinutes());
    }

    public synchronized void stopAutoScheduler() {
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
            scheduledFuture = null;
        }
        autoRunning.set(false);
        log.info("Match scheduler stopped");
    }

    public MatchSchedulerStatusVO status() {
        List<MatchSchedulerTrackVO> trackViews = new ArrayList<>();
        for (Map.Entry<Long, MatchScheduleTrack> entry : scheduleRegistry.snapshot().entrySet()) {
            Long matchId = entry.getKey();
            MatchScheduleTrack track = entry.getValue();
            MatchInfo match = matchInfoMapper.selectById(matchId);
            if (match == null) {
                continue;
            }
            MatchStatus dbStatus = MatchStatus.fromCode(match.getMatchStatus());
            trackViews.add(MatchSchedulerTrackVO.builder()
                    .matchId(matchId)
                    .schedulerPhase(track.currentPhase().name())
                    .dbMatchStatus(match.getMatchStatus())
                    .dbMatchStatusDesc(dbStatus.getDesc())
                    .liveStartedAt(track.getLiveStartedAt())
                    .lastLiveTickAt(track.getLastLiveTickAt())
                    .finishedAt(track.getFinishedAt())
                    .settledAt(track.getSettledAt())
                    .build());
        }
        return MatchSchedulerStatusVO.builder()
                .autoSchedulerRunning(autoRunning.get())
                .enableAutoScheduler(schedulerProperties.isEnableAutoScheduler())
                .tickIntervalSeconds(schedulerProperties.getTickIntervalSeconds())
                .matchDurationMinutes(schedulerProperties.getMatchDurationMinutes())
                .tracks(trackViews)
                .build();
    }

    /** Manual hook: run one full scheduler cycle (all eligible matches). */
    public MatchSchedulerStatusVO triggerAll() {
        tick();
        return status();
    }

    /** Manual hook: process a single match through all applicable rules. */
    public MatchSimulatorStateVO triggerMatch(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            throw new BizException(com.sportbet.common.enums.ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        processMatch(match, LocalDateTime.now());
        return matchSimulatorService.getState(matchId);
    }

    private void tickSafely() {
        try {
            tick();
        } catch (Exception ex) {
            log.error("Match scheduler tick failed", ex);
        }
    }

    private void tick() {
        LocalDateTime now = LocalDateTime.now();
        List<MatchInfo> candidates = matchInfoMapper.selectList(new LambdaQueryWrapper<MatchInfo>()
                .in(MatchInfo::getMatchStatus,
                        MatchStatus.NOT_STARTED.getCode(),
                        MatchStatus.LIVE.getCode(),
                        MatchStatus.FINISHED.getCode())
                .orderByAsc(MatchInfo::getStartTime));
        for (MatchInfo match : candidates) {
            processMatch(match, now);
        }
    }

    private void processMatch(MatchInfo match, LocalDateTime now) {
        MatchScheduleTrack track = scheduleRegistry.trackOf(match.getId());
        syncTrackFromDb(match, track);

        int dbStatus = match.getMatchStatus();
        if (dbStatus == MatchStatus.NOT_STARTED.getCode()) {
            tryAutoKickoff(match, track, now);
            return;
        }
        if (dbStatus == MatchStatus.LIVE.getCode()) {
            tryLiveTick(match, track, now);
            tryAutoFinish(match, track, now);
            return;
        }
        if (dbStatus == MatchStatus.FINISHED.getCode()
                || dbStatus == MatchStatus.CANCELLED.getCode()) {
            tryAutoSettle(match, track, now);
        }
    }

    private void syncTrackFromDb(MatchInfo match, MatchScheduleTrack track) {
        int dbStatus = match.getMatchStatus();
        if (dbStatus == MatchStatus.LIVE.getCode() && track.currentPhase() == MatchSchedulerPhase.NOT_STARTED) {
            track.markLiveStarted(match.getStartTime() != null ? match.getStartTime() : LocalDateTime.now());
            track.getKickoffAttempted().set(true);
        }
        if ((dbStatus == MatchStatus.FINISHED.getCode() || dbStatus == MatchStatus.CANCELLED.getCode())
                && track.currentPhase().ordinal() < MatchSchedulerPhase.FINISHED.ordinal()) {
            track.markFinished(match.getEndTime() != null ? match.getEndTime() : LocalDateTime.now());
            track.getFinishAttempted().set(true);
        }
        if (track.currentPhase() == MatchSchedulerPhase.SETTLED) {
            return;
        }
        if (dbStatus == MatchStatus.FINISHED.getCode() && hasNoUnsettledOrders(match.getId())) {
            track.markSettled(LocalDateTime.now());
            track.getSettleAttempted().set(true);
        }
    }

    /** Rule A: startTime <= now → kickoff. */
    private void tryAutoKickoff(MatchInfo match, MatchScheduleTrack track, LocalDateTime now) {
        if (track.currentPhase().isAtLeast(MatchSchedulerPhase.LIVE)) {
            return;
        }
        if (match.getStartTime() == null || match.getStartTime().isAfter(now)) {
            return;
        }
        if (!track.getKickoffAttempted().compareAndSet(false, true)) {
            return;
        }
        try {
            SimulatorScoreDTO score = new SimulatorScoreDTO();
            score.setHomeScore(0);
            score.setAwayScore(0);
            matchSimulatorService.kickoff(match.getId(), score);
            track.markLiveStarted(now);
            log.info("Scheduler Rule A kickoff: matchId={}", match.getId());
        } catch (BizException ex) {
            track.getKickoffAttempted().set(false);
            log.warn("Scheduler kickoff skipped: matchId={}, reason={}", match.getId(), ex.getMessage());
        }
    }

    /** Rule B: every tick_interval → random score + odds. */
    private void tryLiveTick(MatchInfo match, MatchScheduleTrack track, LocalDateTime now) {
        if (track.getLiveStartedAt() == null) {
            track.markLiveStarted(match.getStartTime() != null ? match.getStartTime() : now);
        }
        LocalDateTime lastTick = track.getLastLiveTickAt() != null ? track.getLastLiveTickAt() : track.getLiveStartedAt();
        long intervalSeconds = Math.max(1, schedulerProperties.getTickIntervalSeconds());
        if (lastTick.plusSeconds(intervalSeconds).isAfter(now)) {
            return;
        }
        try {
            matchSimulatorService.liveTickRandom(match.getId());
            track.markLiveTick(now);
            log.debug("Scheduler Rule B live tick: matchId={}", match.getId());
        } catch (BizException ex) {
            log.warn("Scheduler live tick skipped: matchId={}, reason={}", match.getId(), ex.getMessage());
        }
    }

    /** Rule C: live duration elapsed → finish. */
    private void tryAutoFinish(MatchInfo match, MatchScheduleTrack track, LocalDateTime now) {
        if (track.currentPhase().isAtLeast(MatchSchedulerPhase.FINISHED)) {
            return;
        }
        LocalDateTime liveStart = track.getLiveStartedAt() != null ? track.getLiveStartedAt() : match.getStartTime();
        if (liveStart == null) {
            return;
        }
        long durationMinutes = Math.max(1, schedulerProperties.getMatchDurationMinutes());
        if (liveStart.plusMinutes(durationMinutes).isAfter(now)) {
            return;
        }
        if (!track.getFinishAttempted().compareAndSet(false, true)) {
            return;
        }
        try {
            MatchInfo fresh = matchInfoMapper.selectById(match.getId());
            SimulatorFinishDTO finish = new SimulatorFinishDTO();
            finish.setHomeScore(fresh.getHomeScore());
            finish.setAwayScore(fresh.getAwayScore());
            finish.setStatus(MatchStatus.FINISHED.name());
            matchSimulatorService.finish(match.getId(), finish);
            track.markFinished(now);
            log.info("Scheduler Rule C finish: matchId={}, score={}-{}",
                    match.getId(), fresh.getHomeScore(), fresh.getAwayScore());
        } catch (BizException ex) {
            track.getFinishAttempted().set(false);
            log.warn("Scheduler finish skipped: matchId={}, reason={}", match.getId(), ex.getMessage());
        }
    }

    /** Rule D: finish → settle (MQ via finish + direct settle fallback). */
    private void tryAutoSettle(MatchInfo match, MatchScheduleTrack track, LocalDateTime now) {
        if (track.currentPhase() == MatchSchedulerPhase.SETTLED) {
            return;
        }
        if (!track.getSettleAttempted().compareAndSet(false, true)) {
            if (hasNoUnsettledOrders(match.getId())) {
                track.markSettled(now);
            }
            return;
        }
        try {
            sportsbookService.settleByMatch(match.getId());
            if (hasNoUnsettledOrders(match.getId())) {
                track.markSettled(now);
                log.info("Scheduler Rule D settled: matchId={}", match.getId());
            } else {
                track.getSettleAttempted().set(false);
                log.debug("Scheduler settle pending unsettled orders: matchId={}", match.getId());
            }
        } catch (Exception ex) {
            track.getSettleAttempted().set(false);
            log.warn("Scheduler settle failed: matchId={}", match.getId(), ex);
        }
    }

    private boolean hasNoUnsettledOrders(Long matchId) {
        return betOrderMapper.selectUnsettledByMatchId(matchId).isEmpty();
    }
}
