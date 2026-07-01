package com.sportbet.casino.blackjack.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.blackjack.domain.dto.BjActionDTO;
import com.sportbet.casino.blackjack.domain.dto.BjStartDTO;
import com.sportbet.casino.blackjack.domain.entity.BlackjackActionLog;
import com.sportbet.casino.blackjack.domain.entity.BlackjackHand;
import com.sportbet.casino.blackjack.domain.entity.BlackjackOrder;
import com.sportbet.casino.blackjack.domain.enums.BjAction;
import com.sportbet.casino.blackjack.domain.enums.BjHandOutcome;
import com.sportbet.casino.blackjack.domain.enums.BjOrderStatus;
import com.sportbet.casino.blackjack.domain.enums.BjSettleStatus;
import com.sportbet.casino.blackjack.domain.vo.BjGameStateVO;
import com.sportbet.casino.blackjack.domain.vo.BjHandVO;
import com.sportbet.casino.blackjack.domain.vo.BjSettlementVO;
import com.sportbet.casino.blackjack.engine.BlackjackBetValidator;
import com.sportbet.casino.blackjack.engine.BlackjackDeckEngine;
import com.sportbet.casino.blackjack.engine.BlackjackRulesEngine;
import com.sportbet.casino.blackjack.engine.BlackjackSettlementEngine;
import com.sportbet.casino.blackjack.engine.model.BlackjackGameContext;
import com.sportbet.casino.blackjack.engine.model.GameRound;
import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.casino.blackjack.engine.model.SettlementResult;
import com.sportbet.casino.blackjack.mapper.BlackjackActionLogMapper;
import com.sportbet.casino.blackjack.mapper.BlackjackHandMapper;
import com.sportbet.casino.blackjack.mapper.BlackjackOrderMapper;
import com.sportbet.casino.blackjack.mq.BlackjackMessage;
import com.sportbet.casino.blackjack.mq.BlackjackMqConstants;
import com.sportbet.casino.blackjack.mq.BlackjackMqProducer;
import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import com.sportbet.casino.blackjack.service.BlackjackIdempotentService;
import com.sportbet.casino.blackjack.service.BlackjackService;
import com.sportbet.casino.blackjack.service.BlackjackStateMachine;
import com.sportbet.casino.support.CasinoOutboxService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.enums.SettleType;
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
import java.util.List;
import java.util.UUID;

@Service
public class BlackjackServiceImpl implements BlackjackService {

    private static final String ORDER_LOCK_PREFIX = "blackjack:order:lock:";

    private final BlackjackOrderMapper orderMapper;
    private final BlackjackHandMapper handMapper;
    private final BlackjackActionLogMapper actionLogMapper;
    private final BlackjackRulesEngine rulesEngine;
    private final BlackjackSettlementEngine settlementEngine;
    private final BlackjackBetValidator betValidator;
    private final BlackjackProperties properties;
    private final BlackjackStateMachine stateMachine;
    private final BlackjackIdempotentService idempotentService;
    private final CasinoOutboxService casinoOutboxService;
    private final BlackjackMqProducer mqProducer;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public BlackjackServiceImpl(BlackjackOrderMapper orderMapper,
                                BlackjackHandMapper handMapper,
                                BlackjackActionLogMapper actionLogMapper,
                                BlackjackRulesEngine rulesEngine,
                                BlackjackSettlementEngine settlementEngine,
                                BlackjackBetValidator betValidator,
                                BlackjackProperties properties,
                                BlackjackStateMachine stateMachine,
                                BlackjackIdempotentService idempotentService,
                                CasinoOutboxService casinoOutboxService,
                                BlackjackMqProducer mqProducer,
                                RiskEngineService riskEngineService,
                                FundAuditTraceService fundAuditTraceService,
                                SnowflakeIdGenerator snowflakeIdGenerator,
                                StringRedisTemplate stringRedisTemplate,
                                ObjectMapper objectMapper) {
        this.orderMapper = orderMapper;
        this.handMapper = handMapper;
        this.actionLogMapper = actionLogMapper;
        this.rulesEngine = rulesEngine;
        this.settlementEngine = settlementEngine;
        this.betValidator = betValidator;
        this.properties = properties;
        this.stateMachine = stateMachine;
        this.idempotentService = idempotentService;
        this.casinoOutboxService = casinoOutboxService;
        this.mqProducer = mqProducer;
        this.riskEngineService = riskEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BjGameStateVO start(Long userId, String clientIp, BjStartDTO request) {
        if (StringUtils.hasText(request.getIdempotentKey())) {
            BjGameStateVO cached = idempotentService.getCachedStart(userId, request.getIdempotentKey());
            if (cached != null) {
                return cached;
            }
        }

        BigDecimal betAmount = request.getBetAmount().setScale(4, RoundingMode.HALF_UP);
        try {
            betValidator.validateBetAmount(betAmount);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, ex.getMessage());
        }
        Long debugSeed = betValidator.resolveDebugSeed(request.getDebugSeed());

        String orderNo = BlackjackMqConstants.ORDER_PREFIX + snowflakeIdGenerator.nextId();
        String traceId = orderNo;
        String idempotentKey = StringUtils.hasText(request.getIdempotentKey()) ? request.getIdempotentKey() : orderNo;

        evaluateRisk(userId, clientIp, orderNo, betAmount);

        LocalDateTime now = LocalDateTime.now();
        BlackjackOrder order = new BlackjackOrder();
        order.setId(snowflakeIdGenerator.nextId());
        order.setTenantId(TenantContext.getTenantId());
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTableId(request.getTableId() != null ? request.getTableId() : 71001L);
        order.setBetAmount(betAmount);
        order.setEffectiveBet(betAmount);
        order.setWinAmount(BigDecimal.ZERO);
        order.setTotalMultiplier(BigDecimal.ZERO);
        order.setStatus(BjOrderStatus.PENDING.getCode());
        order.setIdempotentKey(idempotentKey);
        order.setClientIp(clientIp);
        order.setDebugSeed(debugSeed);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION);
        }

        BlackjackDeckEngine deck = BlackjackDeckEngine.create(properties.getDeckCount(), debugSeed);
        GameRound round = rulesEngine.dealInitial(deck);
        BlackjackGameContext context = BlackjackGameContext.builder()
                .playerHand(round.getPlayerHand())
                .dealerHand(round.getDealerHand())
                .remainingCards(deck.exportRemainingCards())
                .dealerHoleRevealed(false)
                .build();
        persistGameState(order, context, now);

        fundAuditTraceService.append(traceId, userId, orderNo, "CASINO_BET", "BJ_START",
                "blackjack_order", order.getId(), orderNo, betAmount,
                BigDecimal.ZERO, BigDecimal.ZERO, "21点开局，待冻结");

        casinoOutboxService.saveWalletFreeze(
                BlackjackMqConstants.AGGREGATE_TYPE, orderNo, order.getId(), userId, betAmount,
                BlackjackMqConstants.IDEMPOTENT_PREFIX, traceId);

        stateMachine.markPlaying(order);
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);

        publishGameCreated(order);

        BjGameStateVO result = toGameStateVO(order, context);
        if (stateMachine.isRoundFinished(context.getPlayerHand(), context.getDealerHand())) {
            result = finishGame(order, context);
        }

        if (StringUtils.hasText(request.getIdempotentKey())) {
            idempotentService.cacheStart(userId, request.getIdempotentKey(), result);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BjGameStateVO action(Long userId, BjActionDTO request) {
        if (StringUtils.hasText(request.getIdempotentKey())) {
            BjGameStateVO cached = idempotentService.getCachedAction(userId, request.getOrderNo(), request.getIdempotentKey());
            if (cached != null) {
                return cached;
            }
        }

        String lockToken = acquireOrderLock(request.getOrderNo());
        try {
            BlackjackOrder order = orderMapper.selectByOrderNoForUpdate(request.getOrderNo());
            if (order == null || !order.getUserId().equals(userId)) {
                throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
            }
            stateMachine.assertCanAction(order);

            BlackjackGameContext context = loadContext(order);
            BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(context.getRemainingCards());
            BjAction action = BjAction.fromCode(request.getAction());
            HandState player = context.getPlayerHand();
            HandState dealer = context.getDealerHand();
            String cardDrawn = null;

            switch (action) {
                case HIT -> {
                    rulesEngine.hit(player, deck);
                    cardDrawn = player.getCards().get(player.getCards().size() - 1).code();
                }
                case STAND -> {
                    rulesEngine.stand(player);
                    rulesEngine.playDealer(dealer, deck);
                    context.setDealerHoleRevealed(true);
                }
                case DOUBLE -> {
                    rulesEngine.doubleDown(player, deck);
                    cardDrawn = player.getCards().get(player.getCards().size() - 1).code();
                    rulesEngine.playDealer(dealer, deck);
                    context.setDealerHoleRevealed(true);
                }
                default -> throw new BizException(ResultCodeEnum.PARAM_ERROR, "暂不支持分牌");
            }

            context.setRemainingCards(deck.exportRemainingCards());
            saveActionLog(order, action.getCode(), cardDrawn, rulesEngine.handValue(player), LocalDateTime.now());
            persistGameState(order, context, LocalDateTime.now());

            BjGameStateVO result = toGameStateVO(order, context);
            if (stateMachine.isRoundFinished(player, dealer)) {
                result = finishGame(order, context);
            }

            if (StringUtils.hasText(request.getIdempotentKey())) {
                idempotentService.cacheAction(userId, request.getOrderNo(), request.getIdempotentKey(), result);
            }
            return result;
        } finally {
            releaseOrderLock(request.getOrderNo(), lockToken);
        }
    }

    @Override
    public BjSettlementVO getResult(Long userId, String orderNo) {
        BlackjackOrder order = orderMapper.selectByOrderNo(orderNo);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        return BjSettlementVO.builder()
                .orderNo(order.getOrderNo())
                .settleStatus(order.getSettleStatus())
                .handOutcome(order.getPlayerOutcome())
                .betAmount(order.getBetAmount())
                .effectiveBet(order.getEffectiveBet())
                .payoutAmount(order.getWinAmount())
                .totalMultiplier(order.getTotalMultiplier())
                .build();
    }

    private BjGameStateVO finishGame(BlackjackOrder order, BlackjackGameContext context) {
        HandState player = context.getPlayerHand();
        HandState dealer = context.getDealerHand();
        context.setDealerHoleRevealed(true);

        if (!rulesEngine.isBust(player) && !player.isStood()
                && !(rulesEngine.isBlackjack(player) && player.getCards().size() == 2)) {
            rulesEngine.stand(player);
        }
        if (!dealer.isStood() && !rulesEngine.isBust(player)) {
            BlackjackDeckEngine deck = BlackjackDeckEngine.fromCardCodes(context.getRemainingCards());
            rulesEngine.playDealer(dealer, deck);
            context.setRemainingCards(deck.exportRemainingCards());
        }

        BjHandOutcome outcome = rulesEngine.resolveOutcome(player, dealer);
        SettlementResult settlement = settlementEngine.settle(order.getBetAmount(), player, outcome);

        stateMachine.markSettling(order);
        order.setEffectiveBet(settlement.getEffectiveBet());
        order.setWinAmount(settlement.getPayoutAmount());
        order.setTotalMultiplier(settlement.getTotalMultiplier());
        order.setSettleStatus(settlement.getSettleStatus().getCode());
        order.setPlayerOutcome(outcome.getCode());
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);

        persistGameState(order, context, LocalDateTime.now());

        String traceId = order.getOrderNo();
        SettleType settleType = resolveSettleType(settlement.getSettleStatus());
        casinoOutboxService.saveWalletSettle(
                BlackjackMqConstants.AGGREGATE_TYPE,
                order.getOrderNo(),
                order.getId(),
                order.getUserId(),
                settlement.getEffectiveBet(),
                settlement.getPayoutAmount(),
                settleType,
                BlackjackMqConstants.IDEMPOTENT_PREFIX,
                traceId);

        publishGameSettled(order);

        stateMachine.markSettled(order);
        order.setSettledAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);

        fundAuditTraceService.append(traceId, order.getUserId(), order.getOrderNo(),
                "CASINO_SETTLE", "BJ_SETTLED", "blackjack_order", order.getId(), order.getOrderNo(),
                settlement.getEffectiveBet(), settlement.getPayoutAmount(), BigDecimal.ZERO, "21点结算完成");

        return toGameStateVO(order, context);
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

    private void persistGameState(BlackjackOrder order, BlackjackGameContext context, LocalDateTime now) {
        try {
            order.setGameStateJson(objectMapper.writeValueAsString(context));
            order.setUpdatedAt(now);
            orderMapper.updateById(order);
            upsertHand(order, 0, "PLAYER", context.getPlayerHand(), now);
            upsertHand(order, 0, "DEALER", context.getDealerHand(), now);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "牌局状态保存失败");
        }
    }

    private void upsertHand(BlackjackOrder order, int handIndex, String role,
                            HandState hand, LocalDateTime now) throws Exception {
        List<BlackjackHand> existing = handMapper.selectByOrderNo(order.getOrderNo()).stream()
                .filter(h -> role.equals(h.getRole()) && handIndex == h.getHandIndex())
                .toList();
        BlackjackHand entity = existing.isEmpty() ? new BlackjackHand() : existing.get(0);
        if (existing.isEmpty()) {
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setOrderId(order.getId());
            entity.setOrderNo(order.getOrderNo());
            entity.setHandIndex(handIndex);
            entity.setRole(role);
            entity.setCreatedAt(now);
        }
        entity.setCardsJson(objectMapper.writeValueAsString(hand.cardCodes()));
        entity.setHandValue(rulesEngine.handValue(hand));
        entity.setIsBlackjack(rulesEngine.isBlackjack(hand) ? 1 : 0);
        entity.setIsBust(rulesEngine.isBust(hand) ? 1 : 0);
        entity.setIsStood(hand.isStood() ? 1 : 0);
        entity.setUpdatedAt(now);
        if (existing.isEmpty()) {
            handMapper.insert(entity);
        } else {
            handMapper.updateById(entity);
        }
    }

    private void saveActionLog(BlackjackOrder order, String action, String cardDrawn,
                               int handValueAfter, LocalDateTime now) {
        BlackjackActionLog log = new BlackjackActionLog();
        log.setId(snowflakeIdGenerator.nextId());
        log.setOrderId(order.getId());
        log.setOrderNo(order.getOrderNo());
        log.setHandIndex(0);
        log.setAction(action);
        log.setCardDrawn(cardDrawn);
        log.setHandValueAfter(handValueAfter);
        log.setCreatedAt(now);
        actionLogMapper.insert(log);
    }

    private BlackjackGameContext loadContext(BlackjackOrder order) {
        try {
            return objectMapper.readValue(order.getGameStateJson(), BlackjackGameContext.class);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_ERROR, "牌局状态解析失败");
        }
    }

    private BjGameStateVO toGameStateVO(BlackjackOrder order, BlackjackGameContext context) {
        boolean revealDealer = context.isDealerHoleRevealed()
                || BjOrderStatus.SETTLED.getCode().equals(order.getStatus())
                || BjOrderStatus.SETTLING.getCode().equals(order.getStatus());
        return BjGameStateVO.builder()
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .playerHand(toHandVO(context.getPlayerHand()))
                .dealerHand(toHandVO(context.getDealerHand(), revealDealer))
                .dealerUpCard(rulesEngine.dealerUpCard(context.getDealerHand()))
                .canHit(rulesEngine.canHit(context.getPlayerHand())
                        && BjOrderStatus.PLAYING.getCode().equals(order.getStatus()))
                .canStand(rulesEngine.canStand(context.getPlayerHand())
                        && BjOrderStatus.PLAYING.getCode().equals(order.getStatus()))
                .canDouble(rulesEngine.canDouble(context.getPlayerHand())
                        && BjOrderStatus.PLAYING.getCode().equals(order.getStatus()))
                .build();
    }

    private BjHandVO toHandVO(HandState hand) {
        return toHandVO(hand, true);
    }

    private BjHandVO toHandVO(HandState hand, boolean revealAll) {
        List<String> cards = revealAll ? hand.cardCodes()
                : List.of(hand.getCards().isEmpty() ? null : hand.getCards().get(0).code());
        return BjHandVO.builder()
                .cards(cards)
                .handValue(revealAll ? rulesEngine.handValue(hand) : rulesEngine.handValue(
                        HandState.builder().cards(List.of(hand.getCards().get(0))).build()))
                .blackjack(revealAll && rulesEngine.isBlackjack(hand))
                .bust(revealAll && rulesEngine.isBust(hand))
                .stood(hand.isStood())
                .doubled(hand.isDoubled())
                .build();
    }

    private void publishGameCreated(BlackjackOrder order) {
        BlackjackMessage message = new BlackjackMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setTableId(order.getTableId());
        message.setBetAmount(order.getBetAmount());
        message.setStatus(order.getStatus());
        message.setDebugSeed(order.getDebugSeed());
        mqProducer.publishGameCreated(message);
    }

    private void publishGameSettled(BlackjackOrder order) {
        BlackjackMessage message = new BlackjackMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setTableId(order.getTableId());
        message.setBetAmount(order.getBetAmount());
        message.setPayoutAmount(order.getWinAmount());
        message.setStatus(order.getStatus());
        message.setSettleStatus(order.getSettleStatus());
        message.setDebugSeed(order.getDebugSeed());
        mqProducer.publishGameSettled(message);
    }

    private SettleType resolveSettleType(BjSettleStatus settleStatus) {
        return switch (settleStatus) {
            case WIN -> SettleType.WIN;
            case PUSH -> SettleType.PUSH;
            case LOSE -> SettleType.LOSE;
        };
    }

    private String acquireOrderLock(String orderNo) {
        String lockKey = ORDER_LOCK_PREFIX + orderNo;
        String token = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, token, Duration.ofSeconds(30));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "牌局处理中，请稍后");
        }
        return token;
    }

    private void releaseOrderLock(String orderNo, String token) {
        String lockKey = ORDER_LOCK_PREFIX + orderNo;
        String current = stringRedisTemplate.opsForValue().get(lockKey);
        if (token != null && token.equals(current)) {
            stringRedisTemplate.delete(lockKey);
        }
    }
}
