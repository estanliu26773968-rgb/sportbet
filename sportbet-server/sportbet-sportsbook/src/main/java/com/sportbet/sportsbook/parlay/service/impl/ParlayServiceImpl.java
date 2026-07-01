package com.sportbet.sportsbook.parlay.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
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
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.domain.enums.BetType;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.domain.enums.SelectionType;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayAddLegDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayLegDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayOrderQueryDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayPlaceDTO;
import com.sportbet.sportsbook.parlay.domain.dto.ParlayRemoveLegDTO;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayConfig;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayItemResult;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.domain.enums.ParlaySettleStatus;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayItemVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOddsCalcVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayOrderVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayPlaceVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlaySlipLegVO;
import com.sportbet.sportsbook.parlay.domain.vo.ParlaySlipVO;
import com.sportbet.sportsbook.parlay.engine.ParlayOddsEngine;
import com.sportbet.sportsbook.parlay.engine.ParlayValidator;
import com.sportbet.sportsbook.parlay.mapper.ParlayConfigMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayItemMapper;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
import com.sportbet.sportsbook.parlay.mq.ParlayMqConstants;
import com.sportbet.sportsbook.parlay.service.ParlayIdempotentService;
import com.sportbet.sportsbook.parlay.service.ParlayService;
import com.sportbet.sportsbook.parlay.support.ParlayCartLeg;
import com.sportbet.sportsbook.parlay.support.ParlayCartStore;
import com.sportbet.sportsbook.parlay.support.ParlayValidatedLeg;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import com.sportbet.sportsbook.util.OddsCalcUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.support.FundAuditTraceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ParlayServiceImpl implements ParlayService {

    private static final int MIN_PARLAY_LEGS = 2;

    private final ParlayOrderMapper parlayOrderMapper;
    private final ParlayItemMapper parlayItemMapper;
    private final ParlayConfigMapper parlayConfigMapper;
    private final OddsInfoMapper oddsInfoMapper;
    private final MatchInfoMapper matchInfoMapper;
    private final ParlayCartStore cartStore;
    private final ParlayIdempotentService idempotentService;
    private final OutboxService outboxService;
    private final RiskEngineService riskEngineService;
    private final RiskExposureService riskExposureService;
    private final LimitEngineService limitEngineService;
    private final LedgerService ledgerService;
    private final FundAuditTraceService fundAuditTraceService;
    private final SportsbookProperties sportsbookProperties;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public ParlayServiceImpl(ParlayOrderMapper parlayOrderMapper,
                             ParlayItemMapper parlayItemMapper,
                             ParlayConfigMapper parlayConfigMapper,
                             OddsInfoMapper oddsInfoMapper,
                             MatchInfoMapper matchInfoMapper,
                             ParlayCartStore cartStore,
                             ParlayIdempotentService idempotentService,
                             OutboxService outboxService,
                             RiskEngineService riskEngineService,
                             RiskExposureService riskExposureService,
                             LimitEngineService limitEngineService,
                             LedgerService ledgerService,
                             FundAuditTraceService fundAuditTraceService,
                             SportsbookProperties sportsbookProperties,
                             SnowflakeIdGenerator snowflakeIdGenerator,
                             ObjectMapper objectMapper) {
        this.parlayOrderMapper = parlayOrderMapper;
        this.parlayItemMapper = parlayItemMapper;
        this.parlayConfigMapper = parlayConfigMapper;
        this.oddsInfoMapper = oddsInfoMapper;
        this.matchInfoMapper = matchInfoMapper;
        this.cartStore = cartStore;
        this.idempotentService = idempotentService;
        this.outboxService = outboxService;
        this.riskEngineService = riskEngineService;
        this.riskExposureService = riskExposureService;
        this.limitEngineService = limitEngineService;
        this.ledgerService = ledgerService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.sportsbookProperties = sportsbookProperties;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public ParlaySlipVO addLeg(Long userId, ParlayAddLegDTO request) {
        ParlayConfig config = loadConfig();
        List<ParlayCartLeg> cart = cartStore.getCart(userId);
        if (cart.size() >= config.getMaxParlayCount()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "串关购物车已满");
        }
        ParlayValidatedLeg validated = validateLeg(request.getLeg(), null);
        ParlayCartLeg cartLeg = toCartLeg(validated);
        cart.add(cartLeg);
        List<ParlayValidatedLeg> validatedCart = cart.stream()
                .map(this::toValidatedLegFromCart)
                .collect(Collectors.toList());
        ParlayValidator.validateSameMatchRule(validatedCart, isAllowSameMatch(config));
        ParlayValidator.validateNoDuplicateOdds(validatedCart);
        cartStore.saveCart(userId, cart);
        return buildSlipVO(cart, null);
    }

    @Override
    public ParlaySlipVO removeLeg(Long userId, ParlayRemoveLegDTO request) {
        List<ParlayCartLeg> cart = cartStore.getCart(userId);
        Iterator<ParlayCartLeg> iterator = cart.iterator();
        boolean removed = false;
        while (iterator.hasNext()) {
            if (iterator.next().getOddsId().equals(request.getOddsId())) {
                iterator.remove();
                removed = true;
                break;
            }
        }
        if (!removed) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "串关选项不存在");
        }
        cartStore.saveCart(userId, cart);
        return buildSlipVO(cart, null);
    }

    @Override
    public ParlayOddsCalcVO calculateOdds(Long userId, BigDecimal stakeAmount) {
        List<ParlayCartLeg> cart = cartStore.getCart(userId);
        List<BigDecimal> oddsList = cart.stream().map(ParlayCartLeg::getOddsValue).collect(Collectors.toList());
        BigDecimal totalOdds = ParlayOddsEngine.calculateTotalOdds(oddsList);
        BigDecimal potentialWin = stakeAmount == null
                ? null
                : ParlayOddsEngine.calculatePotentialWin(stakeAmount, oddsList);
        return ParlayOddsCalcVO.builder()
                .legCount(cart.size())
                .totalOdds(totalOdds)
                .potentialWin(potentialWin)
                .build();
    }

    @Override
    public ParlaySlipVO getSlip(Long userId) {
        return buildSlipVO(cartStore.getCart(userId), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ParlayPlaceVO placeParlayBet(Long userId, String clientIp, ParlayPlaceDTO request) {
        String idempotentKey = requireIdempotentKey(request.getIdempotentKey());
        return idempotentService.withLock(userId, idempotentKey, () ->
                placeParlayBetInternal(userId, clientIp, request, idempotentKey));
    }

    private ParlayPlaceVO placeParlayBetInternal(Long userId, String clientIp, ParlayPlaceDTO request, String idempotentKey) {
        ParlayPlaceVO existing = idempotentService.resolveExisting(userId, idempotentKey);
        if (existing != null) {
            return existing;
        }

        ParlayConfig config = loadConfig();
        BetType betType = parseBetType(request.getBetType());
        validateStake(request.getStakeAmount(), config);
        ParlayValidator.validateLegCount(request.getLegs().size(), MIN_PARLAY_LEGS, config.getMaxParlayCount());

        List<ParlayValidatedLeg> validatedLegs = new ArrayList<>();
        for (ParlayLegDTO leg : request.getLegs()) {
            validatedLegs.add(validateLeg(leg, betType));
        }
        ParlayValidator.validateSameMatchRule(validatedLegs, isAllowSameMatch(config));
        ParlayValidator.validateNoDuplicateOdds(validatedLegs);

        List<BigDecimal> oddsList = validatedLegs.stream()
                .map(leg -> leg.odds().getOdds())
                .collect(Collectors.toList());
        BigDecimal totalOdds = ParlayOddsEngine.calculateTotalOdds(oddsList);
        BigDecimal potentialWin = ParlayOddsEngine.calculatePotentialWin(request.getStakeAmount(), oddsList);

        String orderNo = ParlayMqConstants.ORDER_PREFIX + snowflakeIdGenerator.nextId();
        String traceId = orderNo;

        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("PARLAY_BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(request.getStakeAmount());
        riskDto.setClientIp(clientIp);
        riskDto.setDeviceId(request.getDeviceId());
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
        limitReq.setStake(request.getStakeAmount());
        limitReq.setParlay(true);
        limitReq.setPotentialPayout(potentialWin);
        limitReq.setMatchIds(validatedLegs.stream().map(l -> l.odds().getMatchId()).distinct().collect(Collectors.toList()));
        limitReq.setOddsIds(validatedLegs.stream().map(l -> l.odds().getId()).collect(Collectors.toList()));
        LimitCheckResult limitResult = limitEngineService.checkBetLimits(limitReq);
        if (!limitResult.isAllowed()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, limitResult.getMessage());
        }

        BigDecimal totalLiability = ExposureLiabilityUtil.calcTotalLiability(request.getStakeAmount(), totalOdds);
        List<ExposureLegDTO> exposureLegs = validatedLegs.stream()
                .map(leg -> ExposureLegDTO.builder()
                        .matchId(leg.odds().getMatchId())
                        .oddsId(leg.odds().getId())
                        .marketType(leg.odds().getMarketType())
                        .selection(leg.odds().getSelection())
                        .odds(leg.odds().getOdds())
                        .build())
                .collect(Collectors.toList());
        ExposureCheckRequest exposureReq = ExposureCheckRequest.builder()
                .tenantId(TenantContext.getTenantId())
                .userId(userId)
                .currency("CNY")
                .bizType("PARLAY_BET")
                .bizOrderNo(orderNo)
                .idempotentKey(idempotentKey)
                .stakeAmount(request.getStakeAmount())
                .totalOdds(totalOdds)
                .totalLiability(totalLiability)
                .legs(exposureLegs)
                .build();
        ExposureCheckResult exposureCheck = riskExposureService.checkExposure(exposureReq);
        if (!exposureCheck.isAllowed()) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, exposureCheck.getMessage());
        }

        LedgerCommand freezeCmd = buildLedgerCommand(userId, orderNo, request.getStakeAmount(),
                "PARLAY:FREEZE:" + orderNo, LedgerBizType.SPORT_BET);
        LedgerResult freezeResult = ledgerService.freeze(freezeCmd);
        if (!freezeResult.isSuccess()) {
            throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH,
                    freezeResult.getMessage() != null ? freezeResult.getMessage() : "余额不足");
        }

        ExposureReserveResult exposureReserve;
        try {
            exposureReserve = riskExposureService.reserveExposure(exposureReq);
        } catch (Exception ex) {
            refundWalletFreeze(userId, orderNo, request.getStakeAmount());
            throw ex;
        }

        LocalDateTime now = LocalDateTime.now();
        try {
            ParlayOrder order = new ParlayOrder();
            order.setId(snowflakeIdGenerator.nextId());
            order.setTenantId(TenantContext.getTenantId());
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setBetType(betType.getCode());
            order.setBetCount(validatedLegs.size());
            order.setStakeAmount(request.getStakeAmount().setScale(4, RoundingMode.HALF_UP));
            order.setTotalOdds(totalOdds);
            order.setPotentialWin(potentialWin);
            order.setActualWin(BigDecimal.ZERO);
            order.setStatus(ParlayOrderStatus.ACCEPTED.getCode());
            order.setFreezeLedgerId(freezeResult.getLedgerId());
            order.setIdempotentKey(idempotentKey);
            order.setClientIp(clientIp);
            order.setCreatedAt(now);
            order.setUpdatedAt(now);
            parlayOrderMapper.insert(order);

            int legIndex = 1;
            for (ParlayValidatedLeg leg : validatedLegs) {
                ParlayItem item = new ParlayItem();
                item.setId(snowflakeIdGenerator.nextId());
                item.setTenantId(order.getTenantId());
                item.setParlayOrderId(order.getId());
                item.setOrderNo(orderNo);
                item.setLegIndex(legIndex++);
                item.setMatchId(leg.odds().getMatchId());
                item.setOddsId(leg.odds().getId());
                item.setMarketType(leg.odds().getMarketType());
                item.setSelection(leg.odds().getSelection());
                item.setHandicap(leg.odds().getHandicap());
                item.setOddsValue(leg.odds().getOdds());
                item.setOddsVersion(leg.odds().getVersion());
                item.setCreatedAt(now);
                parlayItemMapper.insert(item);
            }

            riskExposureService.commitExposure(orderNo);

            fundAuditTraceService.append(traceId, userId, orderNo, "SPORT_PARLAY", "PARLAY_CONFIRMED",
                    "sport_parlay_order", order.getId(), orderNo, order.getStakeAmount(),
                    BigDecimal.ZERO, BigDecimal.ZERO, "串关钱包同步冻结成功");
            cartStore.clearCart(userId);

            ParlayPlaceVO result = ParlayPlaceVO.builder()
                    .orderNo(orderNo)
                    .betCount(order.getBetCount())
                    .stakeAmount(order.getStakeAmount())
                    .totalOdds(totalOdds)
                    .potentialWin(potentialWin)
                    .status(order.getStatus())
                    .statusDesc(ParlayOrderStatus.ACCEPTED.getDesc())
                    .build();
            idempotentService.cache(userId, idempotentKey, result);
            return result;
        } catch (DuplicateKeyException dupEx) {
            riskExposureService.releaseExposure(exposureReserve.getReservationNo(), "DUPLICATE");
            refundWalletFreeze(userId, orderNo, request.getStakeAmount());
            return idempotentService.handleDuplicate(userId, idempotentKey, dupEx);
        } catch (Exception ex) {
            riskExposureService.releaseExposure(exposureReserve.getReservationNo(), "ORDER_FAILED");
            refundWalletFreeze(userId, orderNo, request.getStakeAmount());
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
                "PARLAY:UNFREEZE:" + orderNo, LedgerBizType.SPORT_BET);
        ledgerService.refund(refund);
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

    private ParlayValidatedLeg validateLeg(ParlayLegDTO leg, BetType requiredBetType) {
        OddsInfo odds = oddsInfoMapper.selectByIdForUpdate(leg.getOddsId());
        if (odds == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赔率不存在");
        }
        if (odds.getStatus() != OddsStatus.OPEN.getCode()) {
            throw new BizException(ResultCodeEnum.ODDS_CHANGED, "盘口已关闭");
        }
        if (!OddsCalcUtil.oddsMatches(leg.getOddsValue(), odds.getOdds())
                || !leg.getOddsVersion().equals(odds.getVersion())) {
            throw new BizException(ResultCodeEnum.ODDS_CHANGED);
        }
        MatchInfo match = matchInfoMapper.selectById(odds.getMatchId());
        if (match == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "赛事不存在");
        }
        if (requiredBetType != null) {
            validateMatchForBet(match, requiredBetType, odds.getBetType());
        }
        return new ParlayValidatedLeg(odds, match);
    }

    @Override
    public ParlayOrderVO getOrderDetail(Long userId, String orderNo) {
        validateParlayOrderNo(orderNo);
        ParlayOrder order = parlayOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "串关订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        return toParlayOrderVO(order, true);
    }

    @Override
    public PageResult<ParlayOrderVO> listOrders(Long userId, ParlayOrderQueryDTO query) {
        LambdaQueryWrapper<ParlayOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ParlayOrder::getUserId, userId);
        if (StringUtils.hasText(query.getOrderNo())) {
            validateParlayOrderNo(query.getOrderNo());
            wrapper.eq(ParlayOrder::getOrderNo, query.getOrderNo());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(ParlayOrder::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(ParlayOrder::getCreatedAt);
        Page<ParlayOrder> page = parlayOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<ParlayOrderVO> records = page.getRecords().stream()
                .map(order -> toParlayOrderVO(order, false))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    private void validateParlayOrderNo(String orderNo) {
        if (!StringUtils.hasText(orderNo) || !orderNo.startsWith(ParlayMqConstants.ORDER_PREFIX)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "非串关订单号");
        }
    }

    private ParlayOrderVO toParlayOrderVO(ParlayOrder order, boolean withItems) {
        ParlayOrderStatus status = ParlayOrderStatus.fromCode(order.getStatus());
        ParlaySettleStatus settleStatus = ParlaySettleStatus.fromCode(order.getSettleStatus());
        ParlayOrderVO.ParlayOrderVOBuilder builder = ParlayOrderVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .betType(order.getBetType())
                .betCount(order.getBetCount())
                .stakeAmount(order.getStakeAmount())
                .totalOdds(order.getTotalOdds())
                .potentialWin(order.getPotentialWin())
                .actualWin(order.getActualWin())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .settleStatus(order.getSettleStatus())
                .settleStatusDesc(settleStatus != null ? settleStatus.getCode() : null)
                .createdAt(order.getCreatedAt())
                .settledAt(order.getSettledAt());
        if (withItems) {
            List<ParlayItem> items = parlayItemMapper.selectByParlayOrderId(order.getId());
            builder.items(items.stream().map(this::toParlayItemVO).collect(Collectors.toList()));
        }
        return builder.build();
    }

    private ParlayItemVO toParlayItemVO(ParlayItem item) {
        MatchInfo match = matchInfoMapper.selectById(item.getMatchId());
        ParlayItemResult itemResult = ParlayItemResult.fromCode(item.getResult());
        return ParlayItemVO.builder()
                .itemId(item.getId())
                .legIndex(item.getLegIndex())
                .matchId(item.getMatchId())
                .homeTeam(match != null ? match.getHomeTeam() : null)
                .awayTeam(match != null ? match.getAwayTeam() : null)
                .oddsId(item.getOddsId())
                .marketType(item.getMarketType())
                .marketTypeDesc(resolveMarketTypeDesc(item.getMarketType()))
                .selection(item.getSelection())
                .selectionDesc(resolveSelectionDesc(item.getSelection()))
                .handicap(item.getHandicap())
                .oddsValue(item.getOddsValue())
                .oddsVersion(item.getOddsVersion())
                .result(item.getResult())
                .resultDesc(itemResult != null ? itemResult.getCode() : null)
                .build();
    }

    private String resolveMarketTypeDesc(String marketType) {
        if (!StringUtils.hasText(marketType)) {
            return marketType;
        }
        if ("MONEYLINE".equalsIgnoreCase(marketType)) {
            return "独赢";
        }
        if (MarketType.isMoneylineCode(marketType)) {
            return MarketType.fromCode(marketType).getDesc();
        }
        try {
            return MarketType.fromCode(marketType).getDesc();
        } catch (IllegalArgumentException ex) {
            return marketType;
        }
    }

    private String resolveSelectionDesc(String selection) {
        if (!StringUtils.hasText(selection)) {
            return selection;
        }
        try {
            return SelectionType.fromCode(selection).getDesc();
        } catch (IllegalArgumentException ex) {
            return selection;
        }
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

    private void validateStake(BigDecimal stake, ParlayConfig config) {
        BigDecimal min = config.getMinStake() != null ? config.getMinStake() : sportsbookProperties.getMinStake();
        BigDecimal max = config.getMaxStake() != null ? config.getMaxStake() : sportsbookProperties.getMaxStake();
        if (stake.compareTo(min) < 0 || stake.compareTo(max) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED);
        }
    }

    private ParlayConfig loadConfig() {
        ParlayConfig config = parlayConfigMapper.selectByTenantId(TenantContext.getTenantId());
        if (config == null) {
            config = new ParlayConfig();
            config.setMaxParlayCount(sportsbookProperties.getMaxParlayCount());
            config.setMinStake(sportsbookProperties.getMinStake());
            config.setMaxStake(sportsbookProperties.getMaxStake());
            config.setAllowSameMatch(0);
            config.setEnabled(1);
        }
        if (config.getEnabled() != null && config.getEnabled() == 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "串关功能未开放");
        }
        return config;
    }

    private boolean isAllowSameMatch(ParlayConfig config) {
        return config.getAllowSameMatch() != null && config.getAllowSameMatch() == 1;
    }

    private BetType parseBetType(String betType) {
        try {
            return BetType.fromCode(betType);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, ex.getMessage());
        }
    }

    private ParlayCartLeg toCartLeg(ParlayValidatedLeg validated) {
        ParlayCartLeg leg = new ParlayCartLeg();
        leg.setOddsId(validated.odds().getId());
        leg.setMatchId(validated.odds().getMatchId());
        leg.setHomeTeam(validated.match().getHomeTeam());
        leg.setAwayTeam(validated.match().getAwayTeam());
        leg.setMarketType(validated.odds().getMarketType());
        leg.setSelection(validated.odds().getSelection());
        leg.setHandicap(validated.odds().getHandicap());
        leg.setOddsValue(validated.odds().getOdds());
        leg.setOddsVersion(validated.odds().getVersion());
        leg.setBetType(validated.odds().getBetType());
        return leg;
    }

    private ParlayValidatedLeg toValidatedLegFromCart(ParlayCartLeg cartLeg) {
        OddsInfo odds = new OddsInfo();
        odds.setId(cartLeg.getOddsId());
        odds.setMatchId(cartLeg.getMatchId());
        odds.setMarketType(cartLeg.getMarketType());
        odds.setSelection(cartLeg.getSelection());
        odds.setHandicap(cartLeg.getHandicap());
        odds.setOdds(cartLeg.getOddsValue());
        odds.setVersion(cartLeg.getOddsVersion());
        odds.setBetType(cartLeg.getBetType());
        MatchInfo match = new MatchInfo();
        match.setId(cartLeg.getMatchId());
        match.setHomeTeam(cartLeg.getHomeTeam());
        match.setAwayTeam(cartLeg.getAwayTeam());
        return new ParlayValidatedLeg(odds, match);
    }

    private ParlaySlipVO buildSlipVO(List<ParlayCartLeg> cart, BigDecimal stakeAmount) {
        List<ParlaySlipLegVO> legs = cart.stream().map(leg -> ParlaySlipLegVO.builder()
                .oddsId(leg.getOddsId())
                .matchId(leg.getMatchId())
                .homeTeam(leg.getHomeTeam())
                .awayTeam(leg.getAwayTeam())
                .marketType(leg.getMarketType())
                .selection(leg.getSelection())
                .handicap(leg.getHandicap())
                .oddsValue(leg.getOddsValue())
                .oddsVersion(leg.getOddsVersion())
                .build()).collect(Collectors.toList());
        List<BigDecimal> oddsList = cart.stream().map(ParlayCartLeg::getOddsValue).collect(Collectors.toList());
        BigDecimal totalOdds = ParlayOddsEngine.calculateTotalOdds(oddsList);
        BigDecimal potentialWin = stakeAmount == null
                ? null
                : ParlayOddsEngine.calculatePotentialWin(stakeAmount, oddsList);
        return ParlaySlipVO.builder()
                .legCount(cart.size())
                .totalOdds(totalOdds)
                .potentialWin(potentialWin)
                .legs(legs)
                .build();
    }

    private void saveWalletFreezeOutbox(Long userId, String orderNo, Long parlayOrderId,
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
            meta.put("parlayOrderId", parlayOrderId);
            meta.put("traceId", traceId);
            meta.put("orderKind", "PARLAY");
            if (StringUtils.hasText(traceId)) {
                msg.setRemark(objectMapper.writeValueAsString(meta));
            }
            outboxService.save("PARLAY_ORDER", orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "串关资金冻结事件写入失败");
        }
    }
}
