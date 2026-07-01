package com.sportbet.slot.reel.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.slot.properties.SlotProperties;
import com.sportbet.slot.reel.domain.dto.ReelSpinDTO;
import com.sportbet.slot.reel.domain.entity.SlotOrder;
import com.sportbet.slot.reel.domain.entity.SlotPaylineConfig;
import com.sportbet.slot.reel.domain.entity.SlotPayoutLog;
import com.sportbet.slot.reel.domain.entity.SlotResult;
import com.sportbet.slot.reel.domain.entity.SlotSymbolConfig;
import com.sportbet.slot.reel.domain.enums.SlotOrderStatus;
import com.sportbet.slot.reel.domain.enums.SlotSettleStatus;
import com.sportbet.slot.reel.domain.enums.SlotSymbolType;
import com.sportbet.slot.reel.domain.vo.PaylineHitVO;
import com.sportbet.slot.reel.domain.vo.ReelSpinResultVO;
import com.sportbet.slot.reel.domain.vo.SlotOrderVO;
import com.sportbet.slot.reel.engine.SlotPayoutEngine;
import com.sportbet.slot.reel.engine.SlotRandomEngine;
import com.sportbet.slot.reel.engine.model.PaylineDef;
import com.sportbet.slot.reel.engine.model.PaylineHit;
import com.sportbet.slot.reel.engine.model.PayoutResult;
import com.sportbet.slot.reel.engine.model.ReelGrid;
import com.sportbet.slot.reel.engine.model.SymbolDef;
import com.sportbet.slot.reel.mapper.SlotOrderMapper;
import com.sportbet.slot.reel.mapper.SlotPaylineConfigMapper;
import com.sportbet.slot.reel.mapper.SlotPayoutLogMapper;
import com.sportbet.slot.reel.mapper.SlotResultMapper;
import com.sportbet.slot.reel.mapper.SlotSymbolConfigMapper;
import com.sportbet.slot.reel.mq.ReelSlotMessage;
import com.sportbet.slot.reel.mq.ReelSlotMqConstants;
import com.sportbet.slot.reel.mq.ReelSlotMqProducer;
import com.sportbet.slot.reel.service.ReelSlotIdempotentService;
import com.sportbet.slot.reel.service.ReelSlotService;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import com.sportbet.wallet.support.FundAuditTraceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReelSlotServiceImpl implements ReelSlotService {

    private static final int DEFAULT_REEL_COUNT = 3;
    private static final int DEFAULT_ROW_COUNT = 3;

    private final SlotOrderMapper slotOrderMapper;
    private final SlotResultMapper slotResultMapper;
    private final SlotSymbolConfigMapper slotSymbolConfigMapper;
    private final SlotPaylineConfigMapper slotPaylineConfigMapper;
    private final SlotPayoutLogMapper slotPayoutLogMapper;
    private final SlotRandomEngine slotRandomEngine;
    private final SlotPayoutEngine slotPayoutEngine;
    private final ReelSlotIdempotentService idempotentService;
    private final OutboxService outboxService;
    private final RiskEngineService riskEngineService;
    private final FundAuditTraceService fundAuditTraceService;
    private final ReelSlotMqProducer reelSlotMqProducer;
    private final SlotProperties slotProperties;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public ReelSlotServiceImpl(SlotOrderMapper slotOrderMapper,
                               SlotResultMapper slotResultMapper,
                               SlotSymbolConfigMapper slotSymbolConfigMapper,
                               SlotPaylineConfigMapper slotPaylineConfigMapper,
                               SlotPayoutLogMapper slotPayoutLogMapper,
                               SlotRandomEngine slotRandomEngine,
                               SlotPayoutEngine slotPayoutEngine,
                               ReelSlotIdempotentService idempotentService,
                               OutboxService outboxService,
                               RiskEngineService riskEngineService,
                               FundAuditTraceService fundAuditTraceService,
                               ReelSlotMqProducer reelSlotMqProducer,
                               SlotProperties slotProperties,
                               SnowflakeIdGenerator snowflakeIdGenerator,
                               ObjectMapper objectMapper) {
        this.slotOrderMapper = slotOrderMapper;
        this.slotResultMapper = slotResultMapper;
        this.slotSymbolConfigMapper = slotSymbolConfigMapper;
        this.slotPaylineConfigMapper = slotPaylineConfigMapper;
        this.slotPayoutLogMapper = slotPayoutLogMapper;
        this.slotRandomEngine = slotRandomEngine;
        this.slotPayoutEngine = slotPayoutEngine;
        this.idempotentService = idempotentService;
        this.outboxService = outboxService;
        this.riskEngineService = riskEngineService;
        this.fundAuditTraceService = fundAuditTraceService;
        this.reelSlotMqProducer = reelSlotMqProducer;
        this.slotProperties = slotProperties;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReelSpinResultVO spin(Long userId, String clientIp, ReelSpinDTO request) {
        ReelSpinResultVO cached = idempotentService.getCached(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        String gameCode = resolveGameCode(request);
        BigDecimal betAmount = request.getBetAmount().setScale(4, RoundingMode.HALF_UP);
        validateBetAmount(betAmount);

        Long debugSeed = resolveDebugSeed(request.getDebugSeed());
        List<SymbolDef> symbols = loadSymbols(gameCode);
        List<PaylineDef> paylines = loadPaylines(gameCode);
        if (symbols.isEmpty() || paylines.isEmpty()) {
            throw new BizException(ResultCodeEnum.GAME_OFFLINE, "老虎机配置缺失");
        }

        String orderNo = ReelSlotMqConstants.ORDER_PREFIX + snowflakeIdGenerator.nextId();
        String traceId = orderNo;

        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("SLOT_BET");
        riskDto.setBizOrderNo(orderNo);
        riskDto.setAmount(betAmount);
        riskDto.setClientIp(clientIp);
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }

        ReelGrid grid = slotRandomEngine.spin(DEFAULT_REEL_COUNT, DEFAULT_ROW_COUNT, symbols, debugSeed);
        PayoutResult payout = slotPayoutEngine.calculate(betAmount, grid, paylines, symbols);
        SlotSettleStatus settleStatus = payout.getWinAmount().compareTo(BigDecimal.ZERO) > 0
                ? SlotSettleStatus.WIN : SlotSettleStatus.LOSE;

        LocalDateTime now = LocalDateTime.now();
        SlotOrder order = new SlotOrder();
        order.setId(snowflakeIdGenerator.nextId());
        order.setTenantId(TenantContext.getTenantId());
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setGameCode(gameCode);
        order.setBetAmount(betAmount);
        order.setReelCount(DEFAULT_REEL_COUNT);
        order.setPaylineCount(paylines.size());
        order.setTotalMultiplier(payout.getTotalMultiplier());
        order.setWinAmount(payout.getWinAmount());
        order.setStatus(SlotOrderStatus.SETTLED.getCode());
        order.setSettleStatus(settleStatus.getCode());
        order.setIdempotentKey(request.getIdempotentKey());
        order.setClientIp(clientIp);
        order.setDebugSeed(debugSeed);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setSettledAt(now);

        try {
            slotOrderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            SlotOrder existing = slotOrderMapper.selectByOrderNo(orderNo);
            if (existing != null) {
                return toSpinResult(existing, grid, payout, debugSeed);
            }
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION);
        }

        saveResult(order, grid, payout, now);
        savePayoutLogs(order.getOrderNo(), betAmount, payout.getPaylineHits(), now);

        fundAuditTraceService.append(traceId, userId, orderNo, "SLOT_REEL", "SLOT_SPIN_CREATED",
                "slot_order", order.getId(), orderNo, betAmount,
                payout.getWinAmount(), BigDecimal.ZERO, "自研老虎机转轴完成，待资金冻结结算");

        saveWalletFreezeOutbox(userId, orderNo, order.getId(), betAmount, traceId);
        saveWalletSettleOutbox(order, settleStatus, payout.getWinAmount(), traceId);
        publishSpinCreated(order, settleStatus);

        ReelSpinResultVO result = toSpinResult(order, grid, payout, debugSeed);
        idempotentService.cache(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    public SlotOrderVO getResult(Long userId, String orderNo) {
        if (!orderNo.startsWith(ReelSlotMqConstants.ORDER_PREFIX)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "非自研老虎机订单号");
        }
        SlotOrder order = slotOrderMapper.selectByOrderNo(orderNo);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        SlotResult result = slotResultMapper.selectByOrderNo(orderNo);
        return toOrderVO(order, result);
    }

    private String resolveGameCode(ReelSpinDTO request) {
        if (StringUtils.hasText(request.getGameType())) {
            return request.getGameType();
        }
        if (StringUtils.hasText(request.getGameCode())) {
            return request.getGameCode();
        }
        return "CLASSIC_3X3";
    }

    private void validateBetAmount(BigDecimal betAmount) {
        if (betAmount.compareTo(slotProperties.getReelMinBet()) < 0
                || betAmount.compareTo(slotProperties.getReelMaxBet()) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "下注金额超出限额");
        }
    }

    private Long resolveDebugSeed(Long debugSeed) {
        if (debugSeed == null) {
            return null;
        }
        if (!slotProperties.isReelDebugMode()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "debug 模式未开启");
        }
        return debugSeed;
    }

    private List<SymbolDef> loadSymbols(String gameCode) {
        return slotSymbolConfigMapper.selectEnabledByGameCode(gameCode).stream()
                .map(this::toSymbolDef)
                .collect(Collectors.toList());
    }

    private List<PaylineDef> loadPaylines(String gameCode) {
        List<PaylineDef> paylines = new ArrayList<>();
        for (SlotPaylineConfig config : slotPaylineConfigMapper.selectEnabledByGameCode(gameCode)) {
            try {
                List<Integer> positions = objectMapper.readValue(
                        config.getPositionsJson(), new TypeReference<List<Integer>>() {});
                int[] arr = positions.stream().mapToInt(Integer::intValue).toArray();
                paylines.add(PaylineDef.builder()
                        .lineIndex(config.getLineIndex())
                        .positions(arr)
                        .build());
            } catch (Exception ex) {
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "Payline 配置解析失败");
            }
        }
        return paylines;
    }

    private SymbolDef toSymbolDef(SlotSymbolConfig config) {
        return SymbolDef.builder()
                .symbolCode(config.getSymbolCode())
                .symbolType(SlotSymbolType.fromCode(config.getSymbolType()))
                .weight(config.getWeight())
                .payoutX3(config.getPayoutX3())
                .payoutX4(config.getPayoutX4())
                .payoutX5(config.getPayoutX5())
                .build();
    }

    private void saveResult(SlotOrder order, ReelGrid grid, PayoutResult payout, LocalDateTime now) {
        try {
            SlotResult result = new SlotResult();
            result.setId(snowflakeIdGenerator.nextId());
            result.setOrderId(order.getId());
            result.setOrderNo(order.getOrderNo());
            result.setReelGridJson(objectMapper.writeValueAsString(grid.toView()));
            result.setHitPaylinesJson(objectMapper.writeValueAsString(payout.getPaylineHits()));
            result.setScatterCount(payout.getScatterCount());
            result.setWildCount(payout.getWildCount());
            result.setCreatedAt(now);
            slotResultMapper.insert(result);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "转轴结果保存失败");
        }
    }

    private void savePayoutLogs(String orderNo, BigDecimal betAmount, List<PaylineHit> hits, LocalDateTime now) {
        for (PaylineHit hit : hits) {
            SlotPayoutLog log = new SlotPayoutLog();
            log.setId(snowflakeIdGenerator.nextId());
            log.setOrderNo(orderNo);
            log.setPaylineIndex(hit.getPaylineIndex());
            log.setSymbolCode(hit.getSymbolCode());
            log.setMatchCount(hit.getMatchCount());
            log.setMultiplier(hit.getMultiplier());
            log.setPayoutAmount(betAmount.multiply(hit.getMultiplier()).setScale(4, RoundingMode.HALF_UP));
            log.setCreatedAt(now);
            slotPayoutLogMapper.insert(log);
        }
    }

    private void saveWalletFreezeOutbox(Long userId, String orderNo, Long slotOrderId,
                                        BigDecimal amount, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("FREEZE");
            msg.setIdempotentKey("SPORT:FREEZE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.SLOT_SPIN);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(amount);
            Map<String, Object> meta = new HashMap<>();
            meta.put("slotOrderId", slotOrderId);
            meta.put("traceId", traceId);
            meta.put("orderKind", "SLOT_REEL");
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save("SLOT_ORDER", orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "老虎机资金冻结事件写入失败");
        }
    }

    private void saveWalletSettleOutbox(SlotOrder order, SlotSettleStatus settleStatus,
                                        BigDecimal winAmount, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("SETTLE");
            msg.setIdempotentKey("SPORT:SETTLE:" + order.getOrderNo());
            msg.setUserId(order.getUserId());
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.SLOT_REWARD);
            msg.setBizOrderNo(order.getOrderNo());
            msg.setAmount(order.getBetAmount());
            msg.setWinAmount(winAmount);
            msg.setSettleType(settleStatus == SlotSettleStatus.WIN ? SettleType.WIN : SettleType.LOSE);
            Map<String, Object> meta = new HashMap<>();
            meta.put("slotOrderId", order.getId());
            meta.put("settleStatus", settleStatus.getCode());
            meta.put("traceId", traceId);
            meta.put("orderKind", "SLOT_REEL");
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save("SLOT_ORDER", order.getOrderNo(), OutboxEventType.WALLET_SETTLE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "老虎机结算账变事件写入失败");
        }
    }

    private void publishSpinCreated(SlotOrder order, SlotSettleStatus settleStatus) {
        ReelSlotMessage message = new ReelSlotMessage();
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setGameCode(order.getGameCode());
        message.setBetAmount(order.getBetAmount());
        message.setWinAmount(order.getWinAmount());
        message.setSettleStatus(settleStatus.getCode());
        reelSlotMqProducer.publishSpinCreated(message);
    }

    private ReelSpinResultVO toSpinResult(SlotOrder order, ReelGrid grid, PayoutResult payout, Long debugSeed) {
        return ReelSpinResultVO.builder()
                .orderNo(order.getOrderNo())
                .gameCode(order.getGameCode())
                .betAmount(order.getBetAmount())
                .winAmount(order.getWinAmount())
                .totalMultiplier(order.getTotalMultiplier())
                .status(order.getStatus())
                .statusDesc(SlotOrderStatus.SETTLED.getDesc())
                .settleStatus(order.getSettleStatus())
                .settleStatusDesc(resolveSettleDesc(order.getSettleStatus()))
                .reelGrid(grid.toView())
                .paylineHits(toPaylineHitVOs(payout.getPaylineHits(), order.getBetAmount()))
                .scatterCount(payout.getScatterCount())
                .wildCount(payout.getWildCount())
                .debugSeed(debugSeed)
                .build();
    }

    private SlotOrderVO toOrderVO(SlotOrder order, SlotResult result) {
        List<List<String>> grid = parseGrid(result);
        List<PaylineHitVO> hits = parseHits(result, order.getBetAmount());
        return SlotOrderVO.builder()
                .orderNo(order.getOrderNo())
                .gameCode(order.getGameCode())
                .betAmount(order.getBetAmount())
                .winAmount(order.getWinAmount())
                .totalMultiplier(order.getTotalMultiplier())
                .status(order.getStatus())
                .statusDesc(resolveStatusDesc(order.getStatus()))
                .settleStatus(order.getSettleStatus())
                .settleStatusDesc(resolveSettleDesc(order.getSettleStatus()))
                .reelGrid(grid)
                .paylineHits(hits)
                .scatterCount(result == null ? 0 : result.getScatterCount())
                .wildCount(result == null ? 0 : result.getWildCount())
                .createdAt(order.getCreatedAt())
                .settledAt(order.getSettledAt())
                .build();
    }

    private List<PaylineHitVO> toPaylineHitVOs(List<PaylineHit> hits, BigDecimal betAmount) {
        return hits.stream()
                .map(hit -> PaylineHitVO.builder()
                        .paylineIndex(hit.getPaylineIndex())
                        .symbolCode(hit.getSymbolCode())
                        .matchCount(hit.getMatchCount())
                        .multiplier(hit.getMultiplier())
                        .payoutAmount(betAmount.multiply(hit.getMultiplier()).setScale(4, RoundingMode.HALF_UP))
                        .build())
                .collect(Collectors.toList());
    }

    private List<List<String>> parseGrid(SlotResult result) {
        if (result == null || result.getReelGridJson() == null) {
            return List.of();
        }
        try {
            return objectMapper.readValue(result.getReelGridJson(), new TypeReference<List<List<String>>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<PaylineHitVO> parseHits(SlotResult result, BigDecimal betAmount) {
        if (result == null || result.getHitPaylinesJson() == null) {
            return List.of();
        }
        try {
            List<PaylineHit> hits = objectMapper.readValue(result.getHitPaylinesJson(),
                    new TypeReference<List<PaylineHit>>() {});
            return toPaylineHitVOs(hits, betAmount);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String resolveStatusDesc(String status) {
        for (SlotOrderStatus value : SlotOrderStatus.values()) {
            if (value.getCode().equals(status)) {
                return value.getDesc();
            }
        }
        return status;
    }

    private String resolveSettleDesc(String settleStatus) {
        for (SlotSettleStatus value : SlotSettleStatus.values()) {
            if (value.getCode().equals(settleStatus)) {
                return value.getDesc();
            }
        }
        return settleStatus;
    }
}
