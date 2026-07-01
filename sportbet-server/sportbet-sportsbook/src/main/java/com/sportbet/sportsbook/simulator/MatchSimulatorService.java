package com.sportbet.sportsbook.simulator;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.domain.dto.ResultCallbackDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorFinishDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorOddsDTO;
import com.sportbet.sportsbook.domain.dto.simulator.SimulatorScoreDTO;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.domain.enums.BetType;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.domain.vo.MatchSimulatorStateVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.service.SportsbookService;
import com.sportbet.sportsbook.support.SportsbookMockData;
import com.sportbet.sportsbook.util.SportsbookSignUtil;
import com.sportbet.sportsbook.websocket.OddsPushService;
import com.sportbet.sportsbook.websocket.model.MatchUpdatePayload;
import com.sportbet.sportsbook.websocket.model.OddsUpdatePayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Dev/test match lifecycle simulator — persists state to DB so REST betting APIs work.
 * Replaces the WebSocket-only {@code OddsSimulatorService} for automated testing.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "sportbet.sportsbook.simulator-enabled", havingValue = "true", matchIfMissing = true)
public class MatchSimulatorService {

    private static final BigDecimal MIN_ODDS = new BigDecimal("1.01");
    private static final BigDecimal MAX_ODDS = new BigDecimal("10.00");

    private final MatchInfoMapper matchInfoMapper;
    private final OddsInfoMapper oddsInfoMapper;
    private final SportsbookService sportsbookService;
    private final SportsbookProperties sportsbookProperties;
    private final OddsPushService oddsPushService;
    private final MatchScheduleRegistry scheduleRegistry;

    public MatchSimulatorStateVO getState(Long matchId) {
        ensureEnabled();
        MatchInfo match = requireMatch(matchId);
        List<OddsVO> odds = oddsInfoMapper.selectByMatchId(matchId).stream()
                .map(this::toOddsVO)
                .collect(Collectors.toList());
        return MatchSimulatorStateVO.builder()
                .match(toMatchVO(match))
                .odds(odds)
                .build();
    }

    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO kickoff(Long matchId, SimulatorScoreDTO score) {
        ensureEnabled();
        MatchInfo match = requireMatchForUpdate(matchId);
        if (match.getMatchStatus() != MatchStatus.NOT_STARTED.getCode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅未开始赛事可开球");
        }

        match.setMatchStatus(MatchStatus.LIVE.getCode());
        match.setBetStatus(MatchBetStatus.OPEN.getCode());
        match.setHomeScore(score.getHomeScore());
        match.setAwayScore(score.getAwayScore());
        match.setStartTime(LocalDateTime.now());
        match.setEndTime(null);
        match.setResultSource(null);
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);

        closePreMatchOdds(matchId);
        seedLiveOdds(matchId);

        pushMatchUpdate(match);
        log.info("Simulator kickoff: matchId={}, score={}-{}", matchId, score.getHomeScore(), score.getAwayScore());
        return getState(matchId);
    }

    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO updateScore(Long matchId, SimulatorScoreDTO score) {
        ensureEnabled();
        MatchInfo match = requireMatchForUpdate(matchId);
        if (match.getMatchStatus() != MatchStatus.LIVE.getCode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅进行中赛事可更新比分");
        }

        match.setHomeScore(score.getHomeScore());
        match.setAwayScore(score.getAwayScore());
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);

        pushMatchUpdate(match);
        log.info("Simulator score: matchId={}, score={}-{}", matchId, score.getHomeScore(), score.getAwayScore());
        return getState(matchId);
    }

    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO updateOdds(Long matchId, SimulatorOddsDTO request) {
        ensureEnabled();
        requireMatch(matchId);
        OddsInfo odds = oddsInfoMapper.selectByIdForUpdate(request.getOddsId());
        if (odds == null || !matchId.equals(odds.getMatchId())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赔率不存在");
        }

        BigDecimal prevOdds = odds.getOdds();
        odds.setOdds(request.getOdds().setScale(4, RoundingMode.HALF_UP));
        if (request.getStatus() != null) {
            odds.setStatus(request.getStatus());
        }
        odds.setVersion(odds.getVersion() + 1);
        odds.setUpdatedAt(LocalDateTime.now());
        oddsInfoMapper.updateById(odds);

        pushOddsUpdate(odds, prevOdds);
        log.info("Simulator odds: matchId={}, oddsId={}, {} -> {}", matchId, request.getOddsId(), prevOdds, odds.getOdds());
        return getState(matchId);
    }

    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO finish(Long matchId, SimulatorFinishDTO request) {
        ensureEnabled();
        String status = request.getStatus() != null ? request.getStatus() : MatchStatus.FINISHED.name();
        String timestamp = String.valueOf(System.currentTimeMillis());
        String content = SportsbookSignUtil.buildSignContent(
                matchId, request.getHomeScore(), request.getAwayScore(), status, timestamp);
        ResultCallbackDTO callback = new ResultCallbackDTO();
        callback.setMatchId(matchId);
        callback.setHomeScore(request.getHomeScore());
        callback.setAwayScore(request.getAwayScore());
        callback.setStatus(status);
        callback.setTimestamp(timestamp);
        callback.setSign(SportsbookSignUtil.sign(sportsbookProperties.getApiKey(), content));
        sportsbookService.handleResultCallback(callback);

        MatchInfo match = requireMatch(matchId);
        pushMatchUpdate(match);
        log.info("Simulator finish: matchId={}, score={}-{}, status={}",
                matchId, request.getHomeScore(), request.getAwayScore(), status);
        return getState(matchId);
    }

    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO reset(Long matchId) {
        ensureEnabled();
        MatchInfo match = requireMatchForUpdate(matchId);

        match.setHomeScore(0);
        match.setAwayScore(0);
        match.setMatchStatus(MatchStatus.NOT_STARTED.getCode());
        match.setBetStatus(MatchBetStatus.OPEN.getCode());
        match.setStartTime(LocalDateTime.now().plusHours(2));
        match.setEndTime(null);
        match.setResultSource(null);
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);

        reopenPreMatchOdds(matchId);
        closeLiveOdds(matchId);

        pushMatchUpdate(match);
        scheduleRegistry.reset(matchId);
        log.info("Simulator reset: matchId={}", matchId);
        return getState(matchId);
    }

    /**
     * Set startTime to now while keeping NOT_STARTED — ready for scheduler Rule A.
     */
    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO armForSchedule(Long matchId) {
        ensureEnabled();
        MatchInfo match = requireMatchForUpdate(matchId);
        match.setStartTime(LocalDateTime.now());
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);
        scheduleRegistry.reset(matchId);
        log.info("Simulator armed for schedule: matchId={}", matchId);
        return getState(matchId);
    }

    /**
     * Random live progression: score change + one LIVE odds jitter (scheduler Rule B).
     */
    @Transactional(rollbackFor = Exception.class)
    public MatchSimulatorStateVO liveTickRandom(Long matchId) {
        ensureEnabled();
        MatchInfo match = requireMatchForUpdate(matchId);
        if (match.getMatchStatus() != MatchStatus.LIVE.getCode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅进行中赛事可推进滚球");
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int homeScore = match.getHomeScore();
        int awayScore = match.getAwayScore();
        if (random.nextInt(100) < 40) {
            if (random.nextBoolean()) {
                homeScore++;
            } else {
                awayScore++;
            }
        }

        SimulatorScoreDTO score = new SimulatorScoreDTO();
        score.setHomeScore(homeScore);
        score.setAwayScore(awayScore);
        updateScore(matchId, score);

        List<OddsInfo> liveOdds = oddsInfoMapper.selectByMatchId(matchId).stream()
                .filter(o -> BetType.LIVE.getCode().equals(o.getBetType())
                        && o.getStatus() == OddsStatus.OPEN.getCode())
                .toList();
        if (!liveOdds.isEmpty()) {
            OddsInfo target = liveOdds.get(random.nextInt(liveOdds.size()));
            BigDecimal delta = BigDecimal.valueOf(0.01 + random.nextDouble(0.15))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal nextOdds = random.nextBoolean()
                    ? target.getOdds().add(delta)
                    : target.getOdds().subtract(delta);
            nextOdds = clampOdds(nextOdds);

            SimulatorOddsDTO oddsDto = new SimulatorOddsDTO();
            oddsDto.setOddsId(target.getId());
            oddsDto.setOdds(nextOdds);
            updateOdds(matchId, oddsDto);
        }

        return getState(matchId);
    }

    private BigDecimal clampOdds(BigDecimal odds) {
        if (odds.compareTo(MIN_ODDS) < 0) {
            return MIN_ODDS;
        }
        if (odds.compareTo(MAX_ODDS) > 0) {
            return MAX_ODDS;
        }
        return odds.setScale(4, RoundingMode.HALF_UP);
    }

    private void closePreMatchOdds(Long matchId) {
        for (OddsInfo odds : oddsInfoMapper.selectByMatchId(matchId)) {
            if (BetType.PRE_MATCH.getCode().equals(odds.getBetType())) {
                odds.setStatus(OddsStatus.CLOSED.getCode());
                odds.setUpdatedAt(LocalDateTime.now());
                oddsInfoMapper.updateById(odds);
            }
        }
    }

    private void reopenPreMatchOdds(Long matchId) {
        for (OddsInfo odds : oddsInfoMapper.selectByMatchId(matchId)) {
            if (BetType.PRE_MATCH.getCode().equals(odds.getBetType())) {
                odds.setStatus(OddsStatus.OPEN.getCode());
                odds.setUpdatedAt(LocalDateTime.now());
                oddsInfoMapper.updateById(odds);
            }
        }
    }

    private void closeLiveOdds(Long matchId) {
        for (OddsInfo odds : oddsInfoMapper.selectByMatchId(matchId)) {
            if (BetType.LIVE.getCode().equals(odds.getBetType())) {
                odds.setStatus(OddsStatus.CLOSED.getCode());
                odds.setUpdatedAt(LocalDateTime.now());
                oddsInfoMapper.updateById(odds);
            }
        }
    }

    private void seedLiveOdds(Long matchId) {
        List<OddsInfo> preMatchOdds = oddsInfoMapper.selectByMatchId(matchId).stream()
                .filter(o -> BetType.PRE_MATCH.getCode().equals(o.getBetType()))
                .toList();
        for (OddsInfo pre : preMatchOdds) {
            long liveOddsId = resolveLiveOddsId(pre);
            OddsInfo existing = oddsInfoMapper.selectById(liveOddsId);
            BigDecimal baseOdds = pre.getOdds();
            BigDecimal liveOdds = baseOdds.multiply(new BigDecimal("0.95")).setScale(4, RoundingMode.HALF_UP);

            if (existing == null) {
                OddsInfo odds = new OddsInfo();
                odds.setId(liveOddsId);
                odds.setMatchId(matchId);
                odds.setExternalId("LIVE-ODDS-" + liveOddsId);
                odds.setMarketType(pre.getMarketType());
                odds.setBetType(BetType.LIVE.getCode());
                odds.setSelection(pre.getSelection());
                odds.setHandicap(pre.getHandicap());
                odds.setOdds(liveOdds);
                odds.setStatus(OddsStatus.OPEN.getCode());
                odds.setVersion(1);
                odds.setCreatedAt(LocalDateTime.now());
                odds.setUpdatedAt(LocalDateTime.now());
                oddsInfoMapper.insert(odds);
                pushOddsUpdate(odds, liveOdds);
            } else {
                existing.setMarketType(pre.getMarketType());
                existing.setSelection(pre.getSelection());
                existing.setHandicap(pre.getHandicap());
                existing.setOdds(liveOdds);
                existing.setStatus(OddsStatus.OPEN.getCode());
                existing.setVersion(existing.getVersion() + 1);
                existing.setUpdatedAt(LocalDateTime.now());
                oddsInfoMapper.updateById(existing);
                pushOddsUpdate(existing, baseOdds);
            }
        }
    }

    private long resolveLiveOddsId(OddsInfo preMatchOdds) {
        if ("1X2".equalsIgnoreCase(preMatchOdds.getMarketType())) {
            int index = switch (preMatchOdds.getSelection()) {
                case "HOME" -> 0;
                case "DRAW" -> 1;
                case "AWAY" -> 2;
                default -> 0;
            };
            return SportsbookMockData.resolveLiveOddsId(preMatchOdds.getMatchId(), index);
        }
        return SportsbookMockData.resolveLiveOddsIdFromPreMatch(preMatchOdds.getId());
    }

    private void pushMatchUpdate(MatchInfo match) {
        oddsPushService.pushMatchUpdate(MatchUpdatePayload.builder()
                .matchId(match.getId())
                .matchStatus(MatchStatus.fromCode(match.getMatchStatus()).getName())
                .homeScore(match.getHomeScore())
                .awayScore(match.getAwayScore())
                .build());
    }

    private void pushOddsUpdate(OddsInfo odds, BigDecimal prevOdds) {
        oddsPushService.pushOddsUpdate(OddsUpdatePayload.builder()
                .matchId(odds.getMatchId())
                .oddsId(odds.getId())
                .market(odds.getMarketType())
                .selection(odds.getSelection())
                .odds(odds.getOdds())
                .prevOdds(prevOdds)
                .status(OddsStatus.values()[odds.getStatus()].name())
                .version((long) odds.getVersion())
                .build());
    }

    private MatchInfo requireMatch(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        return match;
    }

    private MatchInfo requireMatchForUpdate(Long matchId) {
        MatchInfo match = matchInfoMapper.selectByIdForUpdate(matchId);
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        return match;
    }

    private void ensureEnabled() {
        if (!sportsbookProperties.isSimulatorEnabled()) {
            throw new BizException(ResultCodeEnum.FORBIDDEN, "比赛模拟器未启用");
        }
    }

    private MatchVO toMatchVO(MatchInfo match) {
        MatchStatus status = MatchStatus.fromCode(match.getMatchStatus());
        MatchBetStatus betStatus = MatchBetStatus.values()[match.getBetStatus()];
        return MatchVO.builder()
                .matchId(match.getId())
                .sportType(match.getSportType())
                .leagueName(match.getLeagueName())
                .homeTeam(match.getHomeTeam())
                .awayTeam(match.getAwayTeam())
                .homeScore(match.getHomeScore())
                .awayScore(match.getAwayScore())
                .matchStatus(match.getMatchStatus())
                .matchStatusDesc(status.getDesc())
                .betStatus(match.getBetStatus())
                .betStatusDesc(betStatus.getDesc())
                .startTime(match.getStartTime())
                .endTime(match.getEndTime())
                .build();
    }

    private OddsVO toOddsVO(OddsInfo odds) {
        return OddsVO.builder()
                .oddsId(odds.getId())
                .matchId(odds.getMatchId())
                .marketType(odds.getMarketType())
                .betType(odds.getBetType())
                .selection(odds.getSelection())
                .handicap(odds.getHandicap())
                .odds(odds.getOdds())
                .status(odds.getStatus())
                .version(odds.getVersion())
                .build();
    }
}
