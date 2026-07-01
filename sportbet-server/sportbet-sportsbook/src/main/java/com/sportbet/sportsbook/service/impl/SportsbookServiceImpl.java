package com.sportbet.sportsbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.sportsbook.domain.dto.BetCreateDTO;
import com.sportbet.sportsbook.domain.dto.BetSelectionDTO;
import com.sportbet.sportsbook.domain.dto.MatchQueryDTO;
import com.sportbet.sportsbook.domain.dto.OrderQueryDTO;
import com.sportbet.sportsbook.domain.dto.ResultCallbackDTO;
import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.domain.enums.BetOrderStatus;
import com.sportbet.sportsbook.domain.enums.BetType;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.domain.enums.SelectionType;
import com.sportbet.sportsbook.domain.enums.SettleResult;
import com.sportbet.sportsbook.domain.vo.BetCreateVO;
import com.sportbet.sportsbook.domain.vo.BetDetailVO;
import com.sportbet.sportsbook.domain.vo.BetOrderVO;
import com.sportbet.sportsbook.domain.vo.MatchVO;
import com.sportbet.sportsbook.domain.vo.OddsVO;
import com.sportbet.sportsbook.domain.vo.ResultCallbackVO;
import com.sportbet.sportsbook.mapper.BetDetailMapper;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.mq.SportsbookMessage;
import com.sportbet.sportsbook.mq.SportsbookMqProducer;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.service.SportsbookIdempotentService;
import com.sportbet.sportsbook.service.SportsbookService;
import com.sportbet.sportsbook.util.OddsCalcUtil;
import com.sportbet.sportsbook.util.SettlementUtil;
import com.sportbet.sportsbook.util.SportsbookSignUtil;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.exposure.domain.dto.ExposureCheckRequest;
import com.sportbet.risk.exposure.domain.dto.ExposureLegDTO;
import com.sportbet.risk.exposure.domain.vo.ExposureCheckResult;
import com.sportbet.risk.exposure.domain.vo.ExposureReserveResult;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.risk.exposure.support.ExposureLiabilityUtil;
import com.sportbet.risk.limit.domain.dto.LimitCheckRequest;
import com.sportbet.risk.limit.domain.dto.LimitCheckResult;
import com.sportbet.risk.limit.service.LimitEngineService;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.support.FundAuditTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SportsbookServiceImpl implements SportsbookService {

    private final MatchInfoMapper matchInfoMapper;
    private final OddsInfoMapper oddsInfoMapper;
    private final BetOrderMapper betOrderMapper;
    private final BetDetailMapper betDetailMapper;
    private final LedgerService ledgerService;
    private final SportsbookProperties sportsbookProperties;
    private final SportsbookIdempotentService idempotentService;
    private final SportsbookMqProducer sportsbookMqProducer;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final OutboxService outboxService;
    private final RiskEngineService riskEngineService;
    private final RiskExposureService riskExposureService;
    private final LimitEngineService limitEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final ObjectMapper objectMapper;

    public SportsbookServiceImpl(MatchInfoMapper matchInfoMapper,
                                 OddsInfoMapper oddsInfoMapper,
                                 BetOrderMapper betOrderMapper,
                                 BetDetailMapper betDetailMapper,
                                 LedgerService ledgerService,
                                 SportsbookProperties sportsbookProperties,
                                 SportsbookIdempotentService idempotentService,
                                 SportsbookMqProducer sportsbookMqProducer,
                                 SnowflakeIdGenerator snowflakeIdGenerator,
                                 OutboxService outboxService,
                                 RiskEngineService riskEngineService,
                                 RiskExposureService riskExposureService,
                                 LimitEngineService limitEngineService,
                                 FundAuditTraceService fundAuditTraceService,
                                 ObjectMapper objectMapper) {
        this.matchInfoMapper = matchInfoMapper;
        this.oddsInfoMapper = oddsInfoMapper;
        this.betOrderMapper = betOrderMapper;
        this.betDetailMapper = betDetailMapper;
        this.ledgerService = ledgerService;
        this.sportsbookProperties = sportsbookProperties;
        this.idempotentService = idempotentService;
        this.sportsbookMqProducer = sportsbookMqProducer;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.outboxService = outboxService;
        this.riskEngineService = riskEngineService;
        this.riskExposureService = riskExposureService;
        this.limitEngineService = limitEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResult<MatchVO> listMatches(MatchQueryDTO query) {
        LambdaQueryWrapper<MatchInfo> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getSportType())) {
            wrapper.eq(MatchInfo::getSportType, query.getSportType());
        }
        if (StringUtils.hasText(query.getMatchStatus())) {
            wrapper.eq(MatchInfo::getMatchStatus, MatchStatus.fromName(query.getMatchStatus()).getCode());
        }
        if (StringUtils.hasText(query.getLeagueName())) {
            wrapper.like(MatchInfo::getLeagueName, query.getLeagueName());
        }
        wrapper.orderByAsc(MatchInfo::getStartTime);
        Page<MatchInfo> page = matchInfoMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<MatchVO> records = page.getRecords().stream().map(this::toMatchVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public MatchVO getMatchDetail(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        return toMatchVO(match);
    }

    @Override
    public List<OddsVO> getOdds(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        return oddsInfoMapper.selectByMatchId(matchId).stream()
                .map(this::toOddsVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BetCreateVO placeBet(Long userId, String clientIp, BetCreateDTO request) {
        String idempotentKey = requireIdempotentKey(request.getIdempotentKey());
        Long primaryMatchId = resolvePrimaryMatchId(request);
        return idempotentService.withIdempotentLock(userId, primaryMatchId, idempotentKey, () ->
                placeBetInternal(userId, clientIp, request, idempotentKey));
    }

    private Long resolvePrimaryMatchId(BetCreateDTO request) {
        if (request.getSelections() == null || request.getSelections().isEmpty()) {
            return 0L;
        }
        Long oddsId = request.getSelections().get(0).getOddsId();
        if (oddsId == null) {
            return 0L;
        }
        OddsInfo odds = oddsInfoMapper.selectById(oddsId);
        return odds != null && odds.getMatchId() != null ? odds.getMatchId() : 0L;
    }

    private BetCreateVO placeBetInternal(Long userId, String clientIp, BetCreateDTO request, String idempotentKey) {
        BetCreateVO existing = idempotentService.resolveExistingBet(userId, idempotentKey);
        if (existing != null) {
            return existing;
        }

        BetType betType = parseBetType(request.getBetType());
        validateStake(request.getTotalStake());
        if (request.getSelections().size() > sportsbookProperties.getMaxParlayCount()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED);
        }

        List<ValidatedSelection> validatedSelections = validateSelections(request.getSelections(), betType);
        BigDecimal totalOdds = OddsCalcUtil.multiplyOdds(
                validatedSelections.stream().map(ValidatedSelection::odds).map(OddsInfo::getOdds).toList());
        BigDecimal potentialWin = OddsCalcUtil.calcPotentialWin(request.getTotalStake(), totalOdds);

        String orderNo = "BO" + snowflakeIdGenerator.nextId();
        String traceId = orderNo;

        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(request.getTotalStake());
        riskDto.setClientIp(clientIp);
        riskDto.setDeviceId(request.getDeviceId());
        if (!validatedSelections.isEmpty()) {
            OddsInfo primary = validatedSelections.get(0).odds();
            riskDto.setMatchId(primary.getMatchId());
            riskDto.setMarketId(primary.getId());
        }
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }
        if (RiskDecisionEnum.REVIEW.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "订单需人工审核，请稍后再试");
        }

        LimitCheckRequest limitReq = new LimitCheckRequest();
        limitReq.setUserId(userId);
        limitReq.setCurrency("CNY");
        limitReq.setStake(request.getTotalStake());
        limitReq.setParlay(false);
        limitReq.setPotentialPayout(potentialWin);
        limitReq.setMatchIds(validatedSelections.stream()
                .map(s -> s.odds().getMatchId()).distinct().collect(Collectors.toList()));
        limitReq.setOddsIds(validatedSelections.stream()
                .map(s -> s.odds().getId()).collect(Collectors.toList()));
        LimitCheckResult limitResult = limitEngineService.checkBetLimits(limitReq);
        if (!limitResult.isAllowed()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, limitResult.getMessage());
        }

        BigDecimal totalLiability = ExposureLiabilityUtil.calcTotalLiability(request.getTotalStake(), totalOdds);
        List<ExposureLegDTO> exposureLegs = validatedSelections.stream()
                .map(sel -> ExposureLegDTO.builder()
                        .matchId(sel.odds().getMatchId())
                        .oddsId(sel.odds().getId())
                        .marketType(sel.odds().getMarketType())
                        .selection(sel.odds().getSelection())
                        .odds(sel.odds().getOdds())
                        .build())
                .collect(Collectors.toList());
        ExposureCheckRequest exposureReq = ExposureCheckRequest.builder()
                .tenantId(TenantContext.getTenantId())
                .userId(userId)
                .currency("CNY")
                .bizType("SPORT_BET")
                .bizOrderNo(orderNo)
                .idempotentKey(idempotentKey)
                .stakeAmount(request.getTotalStake())
                .totalOdds(totalOdds)
                .totalLiability(totalLiability)
                .legs(exposureLegs)
                .build();
        ExposureCheckResult exposureCheck = riskExposureService.checkExposure(exposureReq);
        if (!exposureCheck.isAllowed()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, exposureCheck.getMessage());
        }

        LedgerCommand freezeCmd = buildLedgerCommand(userId, orderNo, request.getTotalStake(),
                "SPORT:FREEZE:" + orderNo, LedgerBizType.SPORT_BET);
        LedgerResult freezeResult = ledgerService.freeze(freezeCmd);
        if (!freezeResult.isSuccess()) {
            throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH,
                    freezeResult.getMessage() != null ? freezeResult.getMessage() : "余额不足");
        }

        ExposureReserveResult exposureReserve;
        try {
            exposureReserve = riskExposureService.reserveExposure(exposureReq);
        } catch (Exception ex) {
            refundWalletFreeze(userId, orderNo, request.getTotalStake());
            throw ex;
        }

        try {
            BetOrder order = new BetOrder();
            order.setTenantId(TenantContext.getTenantId());
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setBetType(betType.getCode());
            order.setBetCount(request.getSelections().size());
            order.setTotalStake(request.getTotalStake().setScale(4, RoundingMode.HALF_UP));
            order.setTotalOdds(totalOdds);
            order.setPotentialWin(potentialWin);
            order.setActualWin(BigDecimal.ZERO);
            order.setStatus(BetOrderStatus.FROZEN.getCode());
            order.setFreezeLedgerId(freezeResult.getLedgerId());
            order.setClientIp(clientIp);
            order.setIdempotentKey(idempotentKey);
            order.setCreatedAt(LocalDateTime.now());
            betOrderMapper.insert(order);

            BigDecimal stakePerLeg = request.getSelections().size() == 1
                    ? order.getTotalStake()
                    : order.getTotalStake().divide(BigDecimal.valueOf(request.getSelections().size()),
                    4, RoundingMode.HALF_UP);

            for (ValidatedSelection selection : validatedSelections) {
                BetDetail detail = new BetDetail();
                detail.setBetOrderId(order.getId());
                detail.setOrderNo(orderNo);
                detail.setMatchId(selection.odds().getMatchId());
                detail.setOddsId(selection.odds().getId());
                detail.setMarketType(selection.odds().getMarketType());
                detail.setSelection(selection.odds().getSelection());
                detail.setHandicap(selection.odds().getHandicap());
                detail.setOddsValue(selection.odds().getOdds());
                detail.setOddsVersion(selection.odds().getVersion());
                detail.setStake(stakePerLeg);
                detail.setCreatedAt(LocalDateTime.now());
                betDetailMapper.insert(detail);
            }

            riskExposureService.commitExposure(orderNo);

            fundAuditTraceService.append(traceId, userId, orderNo, "SPORT_BET", "BET_CONFIRMED",
                    "bet_order", order.getId(), orderNo, order.getTotalStake(),
                    BigDecimal.ZERO, BigDecimal.ZERO, "钱包同步冻结成功");

            publishBetEvent(orderNo, userId, betType.getCode(), order.getTotalStake());

            BetCreateVO result = BetCreateVO.builder()
                    .orderNo(orderNo)
                    .betType(betType.getCode())
                    .totalStake(order.getTotalStake())
                    .totalOdds(totalOdds)
                    .potentialWin(potentialWin)
                    .status(order.getStatus())
                    .statusDesc(BetOrderStatus.FROZEN.getDesc())
                    .build();
            idempotentService.cacheBet(userId, idempotentKey, result);
            return result;
        } catch (DuplicateKeyException dupEx) {
            riskExposureService.releaseExposure(exposureReserve.getReservationNo(), "DUPLICATE");
            refundWalletFreeze(userId, orderNo, request.getTotalStake());
            return idempotentService.handleDuplicateInsert(userId, idempotentKey, dupEx);
        } catch (Exception ex) {
            riskExposureService.releaseExposure(exposureReserve.getReservationNo(), "ORDER_FAILED");
            refundWalletFreeze(userId, orderNo, request.getTotalStake());
            throw ex;
        }
    }

    private String requireIdempotentKey(String idempotentKey) {
        if (!StringUtils.hasText(idempotentKey)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "idempotentKey不能为空");
        }
        return idempotentKey.trim();
    }

    private void refundWalletFreeze(Long userId, String orderNo, BigDecimal amount) {
        LedgerCommand refund = buildLedgerCommand(userId, orderNo, amount,
                "SPORT:UNFREEZE:" + orderNo, LedgerBizType.SPORT_BET);
        ledgerService.refund(refund);
    }

    @Override
    public PageResult<BetOrderVO> listOrders(Long userId, OrderQueryDTO query) {
        LambdaQueryWrapper<BetOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BetOrder::getUserId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(BetOrder::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getBetType())) {
            wrapper.eq(BetOrder::getBetType, query.getBetType());
        }
        wrapper.orderByDesc(BetOrder::getCreatedAt);
        Page<BetOrder> page = betOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<BetOrderVO> records = page.getRecords().stream()
                .map(order -> toBetOrderVO(order, false))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public BetOrderVO getOrderDetail(Long userId, String orderNo) {
        BetOrder order = betOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        return toBetOrderVO(order, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCallbackVO handleResultCallback(ResultCallbackDTO request) {
        verifySign(request);

        MatchInfo match = matchInfoMapper.selectByIdForUpdate(request.getMatchId());
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }

        MatchStatus newStatus = MatchStatus.fromName(request.getStatus());
        if (match.getMatchStatus() == MatchStatus.FINISHED.getCode()
                && match.getHomeScore().equals(request.getHomeScore())
                && match.getAwayScore().equals(request.getAwayScore())) {
            scheduleResultSettlement(match.getId(), request.getHomeScore(), request.getAwayScore(), request.getStatus());
            return successResponse();
        }

        match.setHomeScore(request.getHomeScore());
        match.setAwayScore(request.getAwayScore());
        match.setMatchStatus(newStatus.getCode());
        match.setBetStatus(MatchBetStatus.CLOSED.getCode());
        match.setEndTime(LocalDateTime.now());
        match.setResultSource("THIRD_PARTY");
        match.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(match);

        scheduleResultSettlement(match.getId(), request.getHomeScore(), request.getAwayScore(), request.getStatus());
        return successResponse();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleByMatch(Long matchId) {
        MatchInfo match = matchInfoMapper.selectById(matchId);
        if (match == null) {
            return;
        }
        if (match.getMatchStatus() != MatchStatus.FINISHED.getCode()
                && match.getMatchStatus() != MatchStatus.CANCELLED.getCode()) {
            return;
        }

        List<BetOrder> orders = betOrderMapper.selectUnsettledByMatchId(matchId);
        for (BetOrder order : orders) {
            settleOrder(order, match);
        }
        publishSettlementEvent(matchId);
    }

    private void settleOrder(BetOrder order, MatchInfo triggerMatch) {
        BetOrder locked = betOrderMapper.selectByOrderNoForUpdate(order.getOrderNo());
        if (locked.getStatus() != BetOrderStatus.FROZEN.getCode()) {
            return;
        }

        List<BetDetail> details = betDetailMapper.selectByBetOrderId(locked.getId());
        Map<Long, MatchInfo> matchCache = new HashMap<>();
        matchCache.put(triggerMatch.getId(), triggerMatch);

        List<String> detailResults = new ArrayList<>();
        for (BetDetail detail : details) {
            MatchInfo match = matchCache.computeIfAbsent(detail.getMatchId(), matchInfoMapper::selectById);
            if (match == null) {
                continue;
            }
            if (detail.getResult() == null) {
                String result = SettlementUtil.evaluateDetail(match, detail);
                detail.setResult(result);
                betDetailMapper.updateById(detail);
            }
            detailResults.add(detail.getResult());
        }

        if (detailResults.stream().anyMatch(r -> r == null)) {
            return;
        }

        SettleResult orderResult = SettlementUtil.evaluateOrder(detailResults);
        settleLedger(locked, orderResult);

        BigDecimal actualWin = orderResult == SettleResult.WIN ? locked.getPotentialWin() : null;
        int claimed = betOrderMapper.transitionToSettled(
                locked.getOrderNo(),
                BetOrderStatus.FROZEN.getCode(),
                BetOrderStatus.SETTLED.getCode(),
                orderResult.getCode(),
                actualWin);
        if (claimed == 0) {
            log.debug("settleOrder skipped (already settled), orderNo={}", locked.getOrderNo());
            return;
        }
        riskExposureService.releaseOnSettle(locked.getOrderNo(), orderResult.getCode());
    }

    private void settleLedger(BetOrder order, SettleResult orderResult) {
        LedgerCommand command = buildLedgerCommand(order.getUserId(), order.getOrderNo(),
                order.getTotalStake(), "SPORT:SETTLE:" + order.getOrderNo(), LedgerBizType.SPORT_SETTLE);
        switch (orderResult) {
            case WIN -> {
                command.setSettleType(SettleType.WIN);
                command.setWinAmount(order.getPotentialWin());
            }
            case LOSE -> command.setSettleType(SettleType.LOSE);
            case VOID -> command.setSettleType(SettleType.PUSH);
            default -> command.setSettleType(SettleType.LOSE);
        }
        LedgerResult result = ledgerService.settle(command);
        order.setSettleLedgerId(result.getLedgerId());
    }

    private List<ValidatedSelection> validateSelections(List<BetSelectionDTO> selections, BetType betType) {
        List<ValidatedSelection> validated = new ArrayList<>();
        for (BetSelectionDTO selection : selections) {
            OddsInfo odds = oddsInfoMapper.selectByIdForUpdate(selection.getOddsId());
            if (odds == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "赔率不存在");
            }
            MatchInfo match = matchInfoMapper.selectById(odds.getMatchId());
            if (match == null) {
                throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
            }
            validateMatchForBet(match, betType, odds.getBetType());
            if (odds.getStatus() != OddsStatus.OPEN.getCode()) {
                throw new BizException(ResultCodeEnum.MATCH_CLOSED, "赔率已关闭");
            }
            if (!OddsCalcUtil.oddsMatches(selection.getOddsValue(), odds.getOdds())
                    || !selection.getOddsVersion().equals(odds.getVersion())) {
                throw new BizException(ResultCodeEnum.ODDS_CHANGED);
            }
            validated.add(new ValidatedSelection(odds, match));
        }
        return validated;
    }

    private void validateMatchForBet(MatchInfo match, BetType betType, String oddsBetType) {
        if (match.getBetStatus() != MatchBetStatus.OPEN.getCode()) {
            throw new BizException(ResultCodeEnum.MATCH_CLOSED);
        }
        if (!betType.getCode().equalsIgnoreCase(oddsBetType)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "投注类型与赔率不匹配");
        }
        if (betType == BetType.PRE_MATCH) {
            if (match.getMatchStatus() != MatchStatus.NOT_STARTED.getCode()) {
                throw new BizException(ResultCodeEnum.MATCH_CLOSED, "赛前盘已关闭");
            }
        } else if (match.getMatchStatus() != MatchStatus.LIVE.getCode()) {
            throw new BizException(ResultCodeEnum.MATCH_CLOSED, "滚球盘未开放");
        }
    }

    private void validateStake(BigDecimal stake) {
        if (stake.compareTo(sportsbookProperties.getMinStake()) < 0
                || stake.compareTo(sportsbookProperties.getMaxStake()) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED);
        }
    }

    private BetType parseBetType(String betType) {
        try {
            return BetType.fromCode(betType);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, ex.getMessage());
        }
    }

    private void verifySign(ResultCallbackDTO request) {
        String content = SportsbookSignUtil.buildSignContent(
                request.getMatchId(), request.getHomeScore(), request.getAwayScore(),
                request.getStatus(), request.getTimestamp());
        if (!SportsbookSignUtil.verify(sportsbookProperties.getApiKey(), content, request.getSign())) {
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
    }

    private LedgerCommand buildLedgerCommand(Long userId, String orderNo, BigDecimal amount,
                                             String idempotentKey, LedgerBizType bizType) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(userId);
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(bizType);
        command.setBizOrderNo(orderNo);
        command.setAmount(amount);
        return command;
    }

    private void saveWalletFreezeOutbox(Long userId, String orderNo, Long betOrderId,
                                        BigDecimal amount, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("FREEZE");
            msg.setIdempotentKey("SPORT:FREEZE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.SPORT_BET);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(amount);
            Map<String, Object> meta = new HashMap<>();
            meta.put("betOrderId", betOrderId);
            meta.put("traceId", traceId);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save("BET_ORDER", orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "资金冻结事件写入失败");
        }
    }

    private void publishBetEvent(String orderNo, Long userId, String betType, BigDecimal stake) {
        SportsbookMessage message = new SportsbookMessage();
        message.setEventType("BET_PLACED");
        message.setBizNo(orderNo);
        message.setUserId(userId);
        message.setBetType(betType);
        message.setAmount(stake);
        sportsbookMqProducer.publishBet(message);
    }

    private void scheduleResultSettlement(Long matchId, Integer homeScore, Integer awayScore, String status) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            publishResultEvent(matchId, homeScore, awayScore, status);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publishResultEvent(matchId, homeScore, awayScore, status);
            }
        });
    }

    private void publishResultEvent(Long matchId, Integer homeScore, Integer awayScore, String status) {
        SportsbookMessage message = new SportsbookMessage();
        message.setEventType("MATCH_RESULT");
        message.setMatchId(matchId);
        message.setHomeScore(homeScore);
        message.setAwayScore(awayScore);
        message.setStatus(status);
        sportsbookMqProducer.publishResult(message);
    }

    private void publishSettlementEvent(Long matchId) {
        SportsbookMessage message = new SportsbookMessage();
        message.setEventType("SETTLEMENT_DONE");
        message.setMatchId(matchId);
        sportsbookMqProducer.publishSettlement(message);
    }

    private MatchVO toMatchVO(MatchInfo match) {
        MatchStatus status = MatchStatus.fromCode(match.getMatchStatus());
        MatchBetStatus betStatus = match.getBetStatus() == MatchBetStatus.CLOSED.getCode()
                ? MatchBetStatus.CLOSED : MatchBetStatus.OPEN;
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
        MarketType marketType = MarketType.fromCode(odds.getMarketType());
        SelectionType selection = SelectionType.fromCode(odds.getSelection());
        return OddsVO.builder()
                .oddsId(odds.getId())
                .matchId(odds.getMatchId())
                .marketType(odds.getMarketType())
                .marketTypeDesc(marketType.getDesc())
                .betType(odds.getBetType())
                .selection(odds.getSelection())
                .selectionDesc(selection.getDesc())
                .handicap(odds.getHandicap())
                .odds(odds.getOdds())
                .status(odds.getStatus())
                .version(odds.getVersion())
                .build();
    }

    private BetOrderVO toBetOrderVO(BetOrder order, boolean withDetails) {
        BetOrderStatus status = BetOrderStatus.fromCode(order.getStatus());
        BetOrderVO.BetOrderVOBuilder builder = BetOrderVO.builder()
                .orderNo(order.getOrderNo())
                .betType(order.getBetType())
                .betCount(order.getBetCount())
                .totalStake(order.getTotalStake())
                .totalOdds(order.getTotalOdds())
                .potentialWin(order.getPotentialWin())
                .actualWin(order.getActualWin())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .displayStatus(BetOrderStatus.resolveDisplayStatus(order.getStatus(), order.getSettleResult()))
                .settleResult(order.getSettleResult())
                .createdAt(order.getCreatedAt())
                .settledAt(order.getSettledAt());
        if (withDetails) {
            List<BetDetail> details = betDetailMapper.selectByOrderNo(order.getOrderNo());
            builder.details(details.stream().map(this::toBetDetailVO).collect(Collectors.toList()));
        }
        return builder.build();
    }

    private BetDetailVO toBetDetailVO(BetDetail detail) {
        MatchInfo match = matchInfoMapper.selectById(detail.getMatchId());
        return BetDetailVO.builder()
                .detailId(detail.getId())
                .matchId(detail.getMatchId())
                .homeTeam(match != null ? match.getHomeTeam() : null)
                .awayTeam(match != null ? match.getAwayTeam() : null)
                .marketType(detail.getMarketType())
                .selection(detail.getSelection())
                .handicap(detail.getHandicap())
                .oddsValue(detail.getOddsValue())
                .stake(detail.getStake())
                .result(detail.getResult())
                .build();
    }

    private ResultCallbackVO successResponse() {
        return ResultCallbackVO.builder().code("SUCCESS").message("success").build();
    }

    private record ValidatedSelection(OddsInfo odds, MatchInfo match) {
    }
}
