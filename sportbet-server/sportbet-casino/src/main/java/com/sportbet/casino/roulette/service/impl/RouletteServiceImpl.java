package com.sportbet.casino.roulette.service.impl;

import com.sportbet.casino.roulette.domain.dto.RlBetItemDTO;
import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.entity.RouletteBetItem;
import com.sportbet.casino.roulette.domain.entity.RouletteOrder;
import com.sportbet.casino.roulette.domain.entity.RouletteSpinResult;
import com.sportbet.casino.roulette.domain.enums.RlBetType;
import com.sportbet.casino.roulette.domain.enums.RlOrderStatus;
import com.sportbet.casino.roulette.domain.enums.RlSettleStatus;
import com.sportbet.casino.roulette.domain.vo.RlBetHitVO;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.engine.RouletteBetValidator;
import com.sportbet.casino.roulette.engine.RoulettePayoutEngine;
import com.sportbet.casino.roulette.engine.RouletteRngEngine;
import com.sportbet.casino.roulette.engine.model.RlBetLine;
import com.sportbet.casino.roulette.engine.model.RlLineResult;
import com.sportbet.casino.roulette.engine.model.RlPayoutResult;
import com.sportbet.casino.roulette.engine.model.SpinOutcome;
import com.sportbet.casino.roulette.mapper.RouletteBetItemMapper;
import com.sportbet.casino.roulette.mapper.RouletteOrderMapper;
import com.sportbet.casino.roulette.mapper.RouletteSpinResultMapper;
import com.sportbet.casino.roulette.mq.RouletteMqConstants;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import com.sportbet.casino.roulette.service.RouletteIdempotentService;
import com.sportbet.casino.roulette.service.RouletteService;
import com.sportbet.casino.roulette.service.RouletteSettlementFacade;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RouletteServiceImpl implements RouletteService {

    private static final String ORDER_LOCK_PREFIX = "roulette:order:lock:";

    private final RouletteOrderMapper orderMapper;
    private final RouletteBetItemMapper betItemMapper;
    private final RouletteSpinResultMapper spinResultMapper;
    private final RouletteRngEngine rngEngine;
    private final RoulettePayoutEngine payoutEngine;
    private final RouletteBetValidator betValidator;
    private final RouletteProperties properties;
    private final RouletteIdempotentService idempotentService;
    private final RouletteSettlementFacade settlementFacade;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final StringRedisTemplate stringRedisTemplate;

    public RouletteServiceImpl(RouletteOrderMapper orderMapper,
                               RouletteBetItemMapper betItemMapper,
                               RouletteSpinResultMapper spinResultMapper,
                               RouletteRngEngine rngEngine,
                               RoulettePayoutEngine payoutEngine,
                               RouletteBetValidator betValidator,
                               RouletteProperties properties,
                               RouletteIdempotentService idempotentService,
                               RouletteSettlementFacade settlementFacade,
                               RiskEngineService riskEngineService,
                               FundAuditTraceService fundAuditTraceService,
                               SnowflakeIdGenerator snowflakeIdGenerator,
                               StringRedisTemplate stringRedisTemplate) {
        this.orderMapper = orderMapper;
        this.betItemMapper = betItemMapper;
        this.spinResultMapper = spinResultMapper;
        this.rngEngine = rngEngine;
        this.payoutEngine = payoutEngine;
        this.betValidator = betValidator;
        this.properties = properties;
        this.idempotentService = idempotentService;
        this.settlementFacade = settlementFacade;
        this.riskEngineService = riskEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RlSpinResultVO place(Long userId, String clientIp, RlPlaceDTO request) {
        if (StringUtils.hasText(request.getIdempotentKey())) {
            RlSpinResultVO cached = idempotentService.getCached(userId, request.getIdempotentKey());
            if (cached != null) {
                return cached;
            }
        }

        String lockKey = request.getIdempotentKey() != null ? request.getIdempotentKey() : String.valueOf(userId);
        String lockToken = acquireLock(lockKey);
        try {
            List<RlBetLine> betLines = toBetLines(request.getBets());
            for (RlBetLine line : betLines) {
                try {
                    betValidator.validateLine(line);
                } catch (IllegalArgumentException ex) {
                    throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, ex.getMessage());
                }
            }

            BigDecimal totalBet = betLines.stream()
                    .map(RlBetLine::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(4, RoundingMode.HALF_UP);
            Long debugSeed = resolveDebugSeed(request.getDebugSeed());

            String orderNo = RouletteMqConstants.ORDER_PREFIX + snowflakeIdGenerator.nextId();
            String traceId = orderNo;
            String idempotentKey = StringUtils.hasText(request.getIdempotentKey()) ? request.getIdempotentKey() : orderNo;

            evaluateRisk(userId, clientIp, orderNo, totalBet);

            SpinOutcome outcome = rngEngine.spin(debugSeed);
            RlPayoutResult payout = payoutEngine.calculate(betLines, outcome);
            RlSettleStatus settleStatus = payout.getSettleStatus();

            LocalDateTime now = LocalDateTime.now();
            RouletteOrder order = new RouletteOrder();
            order.setId(snowflakeIdGenerator.nextId());
            order.setTenantId(TenantContext.getTenantId());
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setTableId(request.getTableId() != null ? request.getTableId() : 72001L);
            order.setTotalBet(totalBet);
            order.setTotalPayout(payout.getTotalPayout());
            order.setSpinResult(outcome.getNumber());
            order.setResultColor(outcome.getColor());
            order.setResultParity(outcome.getParity());
            order.setResultDozen(outcome.getDozen());
            order.setStatus(RlOrderStatus.SETTLED.getCode());
            order.setSettleStatus(settleStatus.getCode());
            order.setIdempotentKey(idempotentKey);
            order.setClientIp(clientIp);
            order.setDebugSeed(debugSeed);
            order.setCreatedAt(now);
            order.setUpdatedAt(now);
            order.setSettledAt(now);

            try {
                orderMapper.insert(order);
            } catch (DuplicateKeyException ex) {
                throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION);
            }

            saveBetItems(order, payout, now);
            saveSpinResult(order, outcome, payout, now);

            fundAuditTraceService.append(traceId, userId, orderNo, "CASINO_BET", "RL_PLACE",
                    "roulette_order", order.getId(), orderNo, totalBet,
                    payout.getTotalPayout(), BigDecimal.ZERO, "轮盘下注结算完成，待资金事件");

            settlementFacade.publishOutboxAndMq(order, payout, traceId);

            RlSpinResultVO result = toSpinResultVO(order, payout);
            if (StringUtils.hasText(request.getIdempotentKey())) {
                idempotentService.cache(userId, request.getIdempotentKey(), result);
            }
            return result;
        } finally {
            releaseLock(lockKey, lockToken);
        }
    }

    @Override
    public RlSpinResultVO getResult(Long userId, String orderNo) {
        RouletteOrder order = orderMapper.selectByOrderNo(orderNo);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        List<RouletteBetItem> items = betItemMapper.selectByOrderNo(orderNo);
        return RlSpinResultVO.builder()
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .settleStatus(order.getSettleStatus())
                .spinResult(order.getSpinResult())
                .color(order.getResultColor())
                .parity(order.getResultParity())
                .dozen(order.getResultDozen())
                .totalBet(order.getTotalBet())
                .totalPayout(order.getTotalPayout())
                .betHits(items.stream().map(this::toBetHitVO).collect(Collectors.toList()))
                .build();
    }

    private List<RlBetLine> toBetLines(List<RlBetItemDTO> bets) {
        List<RlBetLine> lines = new ArrayList<>();
        for (RlBetItemDTO bet : bets) {
            lines.add(RlBetLine.builder()
                    .betType(RlBetType.valueOf(bet.getBetType()))
                    .betNumber(bet.getNumber())
                    .amount(bet.getAmount())
                    .build());
        }
        return lines;
    }

    private Long resolveDebugSeed(Long debugSeed) {
        if (debugSeed == null) {
            return null;
        }
        if (!properties.isDebugMode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "debug 模式未开启");
        }
        return debugSeed;
    }

    private void evaluateRisk(Long userId, String clientIp, String orderNo, BigDecimal amount) {
        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("CASINO_BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(amount);
        riskDto.setClientIp(clientIp);
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.REVIEW.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }
    }

    private void saveBetItems(RouletteOrder order, RlPayoutResult payout, LocalDateTime now) {
        for (RlLineResult line : payout.getLineResults()) {
            RouletteBetItem item = new RouletteBetItem();
            item.setId(snowflakeIdGenerator.nextId());
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setBetType(line.getBetType().name());
            item.setBetNumber(line.getBetNumber());
            item.setBetAmount(line.getBetAmount());
            item.setMultiplier(line.getMultiplier());
            item.setPayoutAmount(line.getPayoutAmount());
            item.setHit(line.isHit() ? 1 : 0);
            item.setCreatedAt(now);
            betItemMapper.insert(item);
        }
    }

    private void saveSpinResult(RouletteOrder order, SpinOutcome outcome, RlPayoutResult payout, LocalDateTime now) {
        RouletteSpinResult spin = new RouletteSpinResult();
        spin.setId(snowflakeIdGenerator.nextId());
        spin.setOrderId(order.getId());
        spin.setOrderNo(order.getOrderNo());
        spin.setSpinNumber(outcome.getNumber());
        spin.setColor(outcome.getColor());
        spin.setParity(outcome.getParity());
        spin.setDozen(outcome.getDozen());
        spin.setCreatedAt(now);
        spinResultMapper.insert(spin);
    }

    private RlSpinResultVO toSpinResultVO(RouletteOrder order, RlPayoutResult payout) {
        return RlSpinResultVO.builder()
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .settleStatus(order.getSettleStatus())
                .spinResult(order.getSpinResult())
                .color(order.getResultColor())
                .parity(order.getResultParity())
                .dozen(order.getResultDozen())
                .totalBet(order.getTotalBet())
                .totalPayout(order.getTotalPayout())
                .betHits(payout.getLineResults().stream().map(line -> RlBetHitVO.builder()
                        .betType(line.getBetType().name())
                        .number(line.getBetNumber())
                        .betAmount(line.getBetAmount())
                        .hit(line.isHit())
                        .multiplier(line.getMultiplier())
                        .payoutAmount(line.getPayoutAmount())
                        .build()).collect(Collectors.toList()))
                .build();
    }

    private RlBetHitVO toBetHitVO(RouletteBetItem item) {
        return RlBetHitVO.builder()
                .betType(item.getBetType())
                .number(item.getBetNumber())
                .betAmount(item.getBetAmount())
                .hit(item.getHit() != null && item.getHit() == 1)
                .multiplier(item.getMultiplier())
                .payoutAmount(item.getPayoutAmount())
                .build();
    }

    private String acquireLock(String key) {
        String lockKey = ORDER_LOCK_PREFIX + key;
        String token = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, token, Duration.ofSeconds(30));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "请求处理中，请稍后");
        }
        return token;
    }

    private void releaseLock(String key, String token) {
        String lockKey = ORDER_LOCK_PREFIX + key;
        String current = stringRedisTemplate.opsForValue().get(lockKey);
        if (token != null && token.equals(current)) {
            stringRedisTemplate.delete(lockKey);
        }
    }
}
