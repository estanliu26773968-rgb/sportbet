package com.sportbet.casino.dragontiger.service.impl;

import com.sportbet.casino.dragontiger.domain.dto.DtBetItemDTO;
import com.sportbet.casino.dragontiger.domain.dto.DtPlaceDTO;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerBetItem;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerOrder;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerResult;
import com.sportbet.casino.dragontiger.domain.enums.DtBetType;
import com.sportbet.casino.dragontiger.domain.enums.DtOrderStatus;
import com.sportbet.casino.dragontiger.domain.enums.DtSettleStatus;
import com.sportbet.casino.dragontiger.domain.vo.DtBetHitVO;
import com.sportbet.casino.dragontiger.domain.vo.DtDealResultVO;
import com.sportbet.casino.dragontiger.domain.vo.DtHistoryItemVO;
import com.sportbet.casino.dragontiger.engine.DragonTigerBetValidator;
import com.sportbet.casino.dragontiger.engine.DragonTigerDealEngine;
import com.sportbet.casino.dragontiger.engine.DragonTigerPayoutEngine;
import com.sportbet.casino.dragontiger.engine.model.DealOutcome;
import com.sportbet.casino.dragontiger.engine.model.DtBetLine;
import com.sportbet.casino.dragontiger.engine.model.DtLineResult;
import com.sportbet.casino.dragontiger.engine.model.DtPayoutResult;
import com.sportbet.casino.dragontiger.mapper.DragonTigerBetItemMapper;
import com.sportbet.casino.dragontiger.mapper.DragonTigerOrderMapper;
import com.sportbet.casino.dragontiger.mapper.DragonTigerResultMapper;
import com.sportbet.casino.dragontiger.mq.DragonTigerMqConstants;
import com.sportbet.casino.dragontiger.properties.DragonTigerProperties;
import com.sportbet.casino.dragontiger.service.DragonTigerIdempotentService;
import com.sportbet.casino.dragontiger.service.DragonTigerService;
import com.sportbet.casino.dragontiger.service.DragonTigerSettlementFacade;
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
public class DragonTigerServiceImpl implements DragonTigerService {

    private static final String ORDER_LOCK_PREFIX = "dragontiger:order:lock:";

    private final DragonTigerOrderMapper orderMapper;
    private final DragonTigerBetItemMapper betItemMapper;
    private final DragonTigerResultMapper resultMapper;
    private final DragonTigerDealEngine dealEngine;
    private final DragonTigerPayoutEngine payoutEngine;
    private final DragonTigerBetValidator betValidator;
    private final DragonTigerProperties properties;
    private final DragonTigerIdempotentService idempotentService;
    private final DragonTigerSettlementFacade settlementFacade;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final StringRedisTemplate stringRedisTemplate;

    public DragonTigerServiceImpl(DragonTigerOrderMapper orderMapper,
                                  DragonTigerBetItemMapper betItemMapper,
                                  DragonTigerResultMapper resultMapper,
                                  DragonTigerDealEngine dealEngine,
                                  DragonTigerPayoutEngine payoutEngine,
                                  DragonTigerBetValidator betValidator,
                                  DragonTigerProperties properties,
                                  DragonTigerIdempotentService idempotentService,
                                  DragonTigerSettlementFacade settlementFacade,
                                  RiskEngineService riskEngineService,
                                  FundAuditTraceService fundAuditTraceService,
                                  SnowflakeIdGenerator snowflakeIdGenerator,
                                  StringRedisTemplate stringRedisTemplate) {
        this.orderMapper = orderMapper;
        this.betItemMapper = betItemMapper;
        this.resultMapper = resultMapper;
        this.dealEngine = dealEngine;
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
    public DtDealResultVO place(Long userId, String clientIp, DtPlaceDTO request) {
        if (StringUtils.hasText(request.getIdempotentKey())) {
            DtDealResultVO cached = idempotentService.getCached(userId, request.getIdempotentKey());
            if (cached != null) {
                return cached;
            }
        }

        String lockKey = request.getIdempotentKey() != null ? request.getIdempotentKey() : String.valueOf(userId);
        String lockToken = acquireLock(lockKey);
        try {
            List<DtBetLine> betLines = toBetLines(request.getBets());
            for (DtBetLine line : betLines) {
                try {
                    betValidator.validateLine(line);
                } catch (IllegalArgumentException ex) {
                    throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, ex.getMessage());
                }
            }

            BigDecimal totalBet = betLines.stream()
                    .map(DtBetLine::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(4, RoundingMode.HALF_UP);
            Long debugSeed = resolveDebugSeed(request.getDebugSeed());

            String orderNo = DragonTigerMqConstants.ORDER_PREFIX + snowflakeIdGenerator.nextId();
            String traceId = orderNo;
            String idempotentKey = StringUtils.hasText(request.getIdempotentKey()) ? request.getIdempotentKey() : orderNo;

            evaluateRisk(userId, clientIp, orderNo, totalBet);

            DealOutcome outcome = dealEngine.deal(debugSeed);
            DtPayoutResult payout = payoutEngine.calculate(betLines, outcome);
            DtSettleStatus settleStatus = payout.getSettleStatus();

            LocalDateTime now = LocalDateTime.now();
            DragonTigerOrder order = new DragonTigerOrder();
            order.setId(snowflakeIdGenerator.nextId());
            order.setTenantId(TenantContext.getTenantId());
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setTableId(request.getTableId() != null ? request.getTableId() : 73001L);
            order.setTotalBet(totalBet);
            order.setTotalPayout(payout.getTotalPayout());
            order.setWinner(outcome.getWinner().getCode());
            order.setDragonCard(outcome.getDragonCard());
            order.setTigerCard(outcome.getTigerCard());
            order.setDragonRank(outcome.getDragonRank());
            order.setTigerRank(outcome.getTigerRank());
            order.setStatus(DtOrderStatus.SETTLED.getCode());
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
            saveResult(order, outcome, now);

            fundAuditTraceService.append(traceId, userId, orderNo, "CASINO_BET", "DT_PLACE",
                    "dragontiger_order", order.getId(), orderNo, totalBet,
                    payout.getTotalPayout(), BigDecimal.ZERO, "龙虎下注结算完成，待资金事件");

            settlementFacade.publishOutboxAndMq(order, payout, traceId);

            DtDealResultVO result = toDealResultVO(order, payout);
            if (StringUtils.hasText(request.getIdempotentKey())) {
                idempotentService.cache(userId, request.getIdempotentKey(), result);
            }
            return result;
        } finally {
            releaseLock(lockKey, lockToken);
        }
    }

    @Override
    public DtDealResultVO getResult(Long userId, String orderNo) {
        DragonTigerOrder order = orderMapper.selectByOrderNo(orderNo);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        List<DragonTigerBetItem> items = betItemMapper.selectByOrderNo(orderNo);
        return DtDealResultVO.builder()
                .orderNo(order.getOrderNo())
                .tableId(order.getTableId())
                .winner(order.getWinner())
                .dragonCard(order.getDragonCard())
                .tigerCard(order.getTigerCard())
                .dragonRank(order.getDragonRank())
                .tigerRank(order.getTigerRank())
                .totalBet(order.getTotalBet())
                .totalPayout(order.getTotalPayout())
                .settleStatus(order.getSettleStatus())
                .debugSeed(order.getDebugSeed())
                .betHits(items.stream().map(this::toBetHitVO).collect(Collectors.toList()))
                .build();
    }

    @Override
    public List<DtHistoryItemVO> history(Long tableId, int limit) {
        Long resolvedTableId = tableId != null ? tableId : 73001L;
        int resolvedLimit = limit > 0 && limit <= 100 ? limit : 20;
        return resultMapper.selectRecentByTable(resolvedTableId, resolvedLimit);
    }

    private List<DtBetLine> toBetLines(List<DtBetItemDTO> bets) {
        List<DtBetLine> lines = new ArrayList<>();
        for (DtBetItemDTO bet : bets) {
            lines.add(DtBetLine.builder()
                    .betType(DtBetType.fromCode(bet.getBetType()))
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

    private void saveBetItems(DragonTigerOrder order, DtPayoutResult payout, LocalDateTime now) {
        for (DtLineResult line : payout.getLineResults()) {
            DragonTigerBetItem item = new DragonTigerBetItem();
            item.setId(snowflakeIdGenerator.nextId());
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setBetType(line.getBetType().getCode());
            item.setBetAmount(line.getBetAmount());
            item.setMultiplier(line.getMultiplier());
            item.setPayoutAmount(line.getPayoutAmount());
            item.setHit(line.isHit() ? 1 : 0);
            item.setCreatedAt(now);
            betItemMapper.insert(item);
        }
    }

    private void saveResult(DragonTigerOrder order, DealOutcome outcome, LocalDateTime now) {
        DragonTigerResult result = new DragonTigerResult();
        result.setId(snowflakeIdGenerator.nextId());
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setTableId(order.getTableId());
        result.setWinner(outcome.getWinner().getCode());
        result.setDragonCard(outcome.getDragonCard());
        result.setTigerCard(outcome.getTigerCard());
        result.setDragonRank(outcome.getDragonRank());
        result.setTigerRank(outcome.getTigerRank());
        result.setDragonRed(outcome.isDragonRed() ? 1 : 0);
        result.setTigerRed(outcome.isTigerRed() ? 1 : 0);
        result.setCreatedAt(now);
        resultMapper.insert(result);
    }

    private DtDealResultVO toDealResultVO(DragonTigerOrder order, DtPayoutResult payout) {
        return DtDealResultVO.builder()
                .orderNo(order.getOrderNo())
                .tableId(order.getTableId())
                .winner(order.getWinner())
                .dragonCard(order.getDragonCard())
                .tigerCard(order.getTigerCard())
                .dragonRank(order.getDragonRank())
                .tigerRank(order.getTigerRank())
                .totalBet(order.getTotalBet())
                .totalPayout(order.getTotalPayout())
                .settleStatus(order.getSettleStatus())
                .debugSeed(order.getDebugSeed())
                .betHits(payout.getLineResults().stream().map(line -> DtBetHitVO.builder()
                        .betType(line.getBetType().getCode())
                        .betAmount(line.getBetAmount())
                        .hit(line.isHit())
                        .multiplier(line.getMultiplier())
                        .payoutAmount(line.getPayoutAmount())
                        .build()).collect(Collectors.toList()))
                .build();
    }

    private DtBetHitVO toBetHitVO(DragonTigerBetItem item) {
        return DtBetHitVO.builder()
                .betType(item.getBetType())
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
