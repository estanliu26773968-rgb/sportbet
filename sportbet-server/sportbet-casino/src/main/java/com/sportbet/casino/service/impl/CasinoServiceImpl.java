package com.sportbet.casino.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.casino.domain.dto.BetAreaDTO;
import com.sportbet.casino.domain.dto.CasinoBetDTO;
import com.sportbet.casino.domain.dto.CasinoOrderQueryDTO;
import com.sportbet.casino.domain.dto.ResultCallbackDTO;
import com.sportbet.casino.domain.entity.CasinoBetOrder;
import com.sportbet.casino.domain.entity.CasinoSession;
import com.sportbet.casino.domain.entity.CasinoSettlement;
import com.sportbet.casino.domain.entity.CasinoTable;
import com.sportbet.casino.domain.enums.BetArea;
import com.sportbet.casino.domain.enums.CasinoOrderStatus;
import com.sportbet.casino.domain.enums.CasinoSessionStatus;
import com.sportbet.casino.domain.enums.CasinoSettleResult;
import com.sportbet.casino.domain.enums.GameType;
import com.sportbet.casino.domain.enums.SettlementStatus;
import com.sportbet.casino.domain.enums.TableRoundStatus;
import com.sportbet.casino.domain.enums.TableStatus;
import com.sportbet.casino.domain.vo.BetAreaVO;
import com.sportbet.casino.domain.vo.CasinoBetCreateVO;
import com.sportbet.casino.domain.vo.CasinoOrderVO;
import com.sportbet.casino.domain.vo.CasinoSessionVO;
import com.sportbet.casino.domain.vo.CasinoTableVO;
import com.sportbet.casino.domain.vo.ResultCallbackVO;
import com.sportbet.casino.mapper.CasinoBetOrderMapper;
import com.sportbet.casino.mapper.CasinoSessionMapper;
import com.sportbet.casino.mapper.CasinoSettlementMapper;
import com.sportbet.casino.mapper.CasinoTableMapper;
import com.sportbet.casino.mq.CasinoMessage;
import com.sportbet.casino.mq.CasinoMqProducer;
import com.sportbet.casino.properties.CasinoProperties;
import com.sportbet.casino.service.CasinoIdempotentService;
import com.sportbet.casino.service.CasinoRoundStateService;
import com.sportbet.casino.service.CasinoService;
import com.sportbet.casino.util.BaccaratSettlementUtil;
import com.sportbet.casino.util.BetLimitUtil;
import com.sportbet.casino.util.CasinoSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CasinoServiceImpl implements CasinoService {

    private final CasinoTableMapper casinoTableMapper;
    private final CasinoSessionMapper casinoSessionMapper;
    private final CasinoBetOrderMapper casinoBetOrderMapper;
    private final CasinoSettlementMapper casinoSettlementMapper;
    private final LedgerService ledgerService;
    private final CasinoProperties casinoProperties;
    private final CasinoIdempotentService idempotentService;
    private final CasinoRoundStateService roundStateService;
    private final CasinoMqProducer casinoMqProducer;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public CasinoServiceImpl(CasinoTableMapper casinoTableMapper,
                             CasinoSessionMapper casinoSessionMapper,
                             CasinoBetOrderMapper casinoBetOrderMapper,
                             CasinoSettlementMapper casinoSettlementMapper,
                             LedgerService ledgerService,
                             CasinoProperties casinoProperties,
                             CasinoIdempotentService idempotentService,
                             CasinoRoundStateService roundStateService,
                             CasinoMqProducer casinoMqProducer,
                             SnowflakeIdGenerator snowflakeIdGenerator,
                             ObjectMapper objectMapper) {
        this.casinoTableMapper = casinoTableMapper;
        this.casinoSessionMapper = casinoSessionMapper;
        this.casinoBetOrderMapper = casinoBetOrderMapper;
        this.casinoSettlementMapper = casinoSettlementMapper;
        this.ledgerService = ledgerService;
        this.casinoProperties = casinoProperties;
        this.idempotentService = idempotentService;
        this.roundStateService = roundStateService;
        this.casinoMqProducer = casinoMqProducer;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<CasinoTableVO> listTables() {
        LambdaQueryWrapper<CasinoTable> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(CasinoTable::getGameType).orderByAsc(CasinoTable::getTableName);
        return casinoTableMapper.selectList(wrapper).stream()
                .map(this::toTableVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CasinoSessionVO getSession(Long userId, Long tableId, String clientIp) {
        CasinoTable table = casinoTableMapper.selectById(tableId);
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        if (table.getStatus() != TableStatus.OPEN.getCode()) {
            throw new BizException(ResultCodeEnum.TABLE_CLOSED);
        }
        ensureRoundNo(table);

        CasinoSession session = casinoSessionMapper.selectActiveByUserAndTable(userId, tableId);
        if (session == null || session.getExpiredAt().isBefore(LocalDateTime.now())) {
            session = createSession(userId, table, clientIp);
        }

        String roundStatus = roundStateService.getRoundStatus(tableId, table.getCurrentRoundNo());
        return CasinoSessionVO.builder()
                .sessionId(session.getId())
                .sessionNo(session.getSessionNo())
                .tableId(table.getId())
                .tableName(table.getTableName())
                .gameType(table.getGameType())
                .currentRoundNo(table.getCurrentRoundNo())
                .roundStatus(roundStatus)
                .tableStatus(table.getStatus())
                .expiredAt(session.getExpiredAt())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CasinoBetCreateVO placeBet(Long userId, String clientIp, CasinoBetDTO request) {
        CasinoBetCreateVO cached = idempotentService.getCachedBet(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        CasinoTable table = casinoTableMapper.selectByIdForUpdate(request.getTableId());
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        if (table.getStatus() != TableStatus.OPEN.getCode()) {
            throw new BizException(ResultCodeEnum.TABLE_CLOSED);
        }
        ensureRoundNo(table);

        String roundNo = table.getCurrentRoundNo();
        String roundStatus = roundStateService.getRoundStatus(table.getId(), roundNo);
        if (!TableRoundStatus.BETTING.getCode().equals(roundStatus)) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "下注已截止");
        }

        CasinoSession session = casinoSessionMapper.selectByIdForUpdate(request.getSessionId());
        validateSession(session, userId, table.getId());

        CasinoBetOrder existing = casinoBetOrderMapper.selectByUserTableRound(userId, table.getId(), roundNo);
        if (existing != null) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "本局已下注");
        }

        validateBetAreas(request.getBetAreas(), table);

        BigDecimal totalStake = request.getBetAreas().stream()
                .map(BetAreaDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(4, RoundingMode.HALF_UP);

        String orderNo = "CO" + snowflakeIdGenerator.nextId();
        CasinoBetOrder order = new CasinoBetOrder();
        order.setOrderNo(orderNo);
        order.setSessionId(session.getId());
        order.setUserId(userId);
        order.setTableId(table.getId());
        order.setProviderId(table.getProviderId());
        order.setRoundNo(roundNo);
        order.setGameType(table.getGameType());
        order.setBetAreas(toJson(request.getBetAreas()));
        order.setTotalStake(totalStake);
        order.setStatus(CasinoOrderStatus.PENDING.getCode());
        order.setWinAmount(BigDecimal.ZERO);
        order.setClientIp(clientIp);
        order.setCreatedAt(LocalDateTime.now());

        try {
            casinoBetOrderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "本局已下注");
        }

        LedgerCommand freezeCmd = buildLedgerCommand(userId, orderNo, totalStake,
                "CASINO:FREEZE:" + orderNo, LedgerBizType.CASINO_BET);
        LedgerResult freezeResult = ledgerService.freeze(freezeCmd);

        order.setStatus(CasinoOrderStatus.FROZEN.getCode());
        order.setFreezeLedgerId(freezeResult.getLedgerId());
        casinoBetOrderMapper.updateById(order);

        publishBetEvent(orderNo, userId, table.getId(), roundNo, totalStake);
        CasinoBetCreateVO result = CasinoBetCreateVO.builder()
                .orderNo(orderNo)
                .roundNo(roundNo)
                .totalStake(totalStake)
                .betAreas(toBetAreaVOList(request.getBetAreas()))
                .status(order.getStatus())
                .statusDesc(CasinoOrderStatus.FROZEN.getDesc())
                .build();
        idempotentService.cacheBet(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    public PageResult<CasinoOrderVO> listOrders(Long userId, CasinoOrderQueryDTO query) {
        LambdaQueryWrapper<CasinoBetOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CasinoBetOrder::getUserId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(CasinoBetOrder::getStatus, query.getStatus());
        }
        if (query.getTableId() != null) {
            wrapper.eq(CasinoBetOrder::getTableId, query.getTableId());
        }
        wrapper.orderByDesc(CasinoBetOrder::getCreatedAt);
        Page<CasinoBetOrder> page = casinoBetOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<CasinoOrderVO> records = page.getRecords().stream()
                .map(this::toOrderVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public CasinoOrderVO getOrderDetail(Long userId, String orderNo) {
        CasinoBetOrder order = casinoBetOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        return toOrderVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCallbackVO handleResultCallback(ResultCallbackDTO request) {
        verifySign(request);
        validateGameResult(request.getResult());

        String callbackId = buildCallbackId(request);
        CasinoSettlement existing = casinoSettlementMapper.selectByCallbackId(callbackId);
        if (existing != null && existing.getStatus() == SettlementStatus.SETTLED.getCode()) {
            return successResponse();
        }

        CasinoTable table = casinoTableMapper.selectByIdForUpdate(request.getTableId());
        if (table == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "桌台不存在");
        }
        if (!request.getSessionNo().equals(table.getCurrentRoundNo())) {
            throw new BizException(ResultCodeEnum.ROUND_NO_ERROR);
        }

        roundStateService.setRoundStatus(table.getId(), request.getSessionNo(), TableRoundStatus.DRAWING);
        roundStateService.setRoundStatus(table.getId(), request.getSessionNo(), TableRoundStatus.SETTLED);

        publishResultEvent(table.getId(), request.getSessionNo(), request.getResult(), callbackId);
        startNextRound(table);
        return successResponse();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleByRound(Long tableId, String roundNo, String gameResult, String callbackId) {
        List<CasinoBetOrder> orders = casinoBetOrderMapper.selectUnsettledByTableAndRound(tableId, roundNo);
        for (CasinoBetOrder order : orders) {
            settleOrder(order, gameResult, callbackId);
        }
        publishSettlementEvent(tableId, roundNo);
    }

    private void settleOrder(CasinoBetOrder order, String gameResult, String callbackId) {
        CasinoBetOrder locked = casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo());
        if (locked.getStatus() != CasinoOrderStatus.FROZEN.getCode()) {
            return;
        }
        if (casinoSettlementMapper.selectByOrderNo(locked.getOrderNo()) != null) {
            return;
        }

        List<BetAreaDTO> betAreas = parseBetAreas(locked.getBetAreas());
        BaccaratSettlementUtil.SettlementSummary summary = BaccaratSettlementUtil.settleOrder(betAreas, gameResult);

        LedgerCommand command = buildLedgerCommand(locked.getUserId(), locked.getOrderNo(),
                locked.getTotalStake(), "CASINO:SETTLE:" + locked.getOrderNo(), LedgerBizType.CASINO_SETTLE);
        switch (summary.resultType()) {
            case WIN -> {
                command.setSettleType(SettleType.WIN);
                command.setWinAmount(summary.totalPayout());
            }
            case PUSH -> command.setSettleType(SettleType.PUSH);
            default -> command.setSettleType(SettleType.LOSE);
        }
        LedgerResult ledgerResult = ledgerService.settle(command);

        locked.setStatus(CasinoOrderStatus.SETTLED.getCode());
        locked.setSettleResult(summary.resultType().getCode());
        locked.setWinAmount(summary.totalPayout());
        locked.setSettleLedgerId(ledgerResult.getLedgerId());
        locked.setSettledAt(LocalDateTime.now());
        casinoBetOrderMapper.updateById(locked);

        CasinoSettlement settlement = new CasinoSettlement();
        settlement.setSettlementNo("CS" + snowflakeIdGenerator.nextId());
        settlement.setOrderNo(locked.getOrderNo());
        settlement.setRoundNo(locked.getRoundNo());
        settlement.setGameResult(buildGameResultJson(gameResult));
        settlement.setWinAmount(summary.totalPayout());
        settlement.setLossAmount(summary.resultType() == CasinoSettleResult.LOSE
                ? locked.getTotalStake() : BigDecimal.ZERO);
        settlement.setNetAmount(summary.netAmount());
        settlement.setResultType(summary.resultType().getCode());
        settlement.setCallbackId(callbackId + ":" + locked.getOrderNo());
        settlement.setStatus(SettlementStatus.SETTLED.getCode());
        settlement.setSettleLedgerId(ledgerResult.getLedgerId());
        settlement.setSettledAt(LocalDateTime.now());
        settlement.setCreatedAt(LocalDateTime.now());
        try {
            casinoSettlementMapper.insert(settlement);
        } catch (DuplicateKeyException ignored) {
            // idempotent per order
        }
    }

    private void startNextRound(CasinoTable table) {
        String nextRound = "R" + snowflakeIdGenerator.nextId();
        table.setCurrentRoundNo(nextRound);
        table.setUpdatedAt(LocalDateTime.now());
        casinoTableMapper.updateById(table);
        roundStateService.initRound(table.getId(), nextRound);
    }

    private void ensureRoundNo(CasinoTable table) {
        if (table.getCurrentRoundNo() == null || table.getCurrentRoundNo().isBlank()) {
            String roundNo = "R" + snowflakeIdGenerator.nextId();
            table.setCurrentRoundNo(roundNo);
            table.setUpdatedAt(LocalDateTime.now());
            casinoTableMapper.updateById(table);
            roundStateService.initRound(table.getId(), roundNo);
        } else {
            roundStateService.initRound(table.getId(), table.getCurrentRoundNo());
        }
    }

    private CasinoSession createSession(Long userId, CasinoTable table, String clientIp) {
        CasinoSession session = new CasinoSession();
        session.setSessionNo("CSN" + snowflakeIdGenerator.nextId());
        session.setUserId(userId);
        session.setTableId(table.getId());
        session.setProviderId(table.getProviderId());
        session.setStatus(CasinoSessionStatus.ACTIVE.getCode());
        session.setClientIp(clientIp);
        session.setStartedAt(LocalDateTime.now());
        session.setExpiredAt(LocalDateTime.now().plusMinutes(casinoProperties.getSessionExpireMinutes()));
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        casinoSessionMapper.insert(session);
        return session;
    }

    private void validateSession(CasinoSession session, Long userId, Long tableId) {
        if (session == null) {
            throw new BizException(ResultCodeEnum.SESSION_EXPIRED);
        }
        if (!session.getUserId().equals(userId) || !session.getTableId().equals(tableId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        if (session.getStatus() != CasinoSessionStatus.ACTIVE.getCode()
                || session.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCodeEnum.SESSION_EXPIRED);
        }
    }

    private void validateBetAreas(List<BetAreaDTO> betAreas, CasinoTable table) {
        for (BetAreaDTO area : betAreas) {
            BetArea.fromCode(area.getArea());
        }
        try {
            BetLimitUtil.validate(betAreas, table.getMinBet(), table.getMaxBet(),
                    table.getBetLimitJson(), objectMapper);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.AREA_LIMIT_EXCEEDED, ex.getMessage());
        }
    }

    private void validateGameResult(String result) {
        BetArea.fromCode(result);
    }

    private void verifySign(ResultCallbackDTO request) {
        String content = CasinoSignUtil.buildSignContent(
                request.getTableId(), request.getSessionNo(), request.getResult(), request.getTimestamp());
        if (!CasinoSignUtil.verify(casinoProperties.getApiKey(), content, request.getSign())) {
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
    }

    private String buildCallbackId(ResultCallbackDTO request) {
        return request.getTableId() + ":" + request.getSessionNo() + ":" + request.getResult();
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

    private CasinoTableVO toTableVO(CasinoTable table) {
        TableStatus status = TableStatus.fromCode(table.getStatus());
        String roundStatus = table.getCurrentRoundNo() == null ? TableRoundStatus.CLOSED.getCode()
                : roundStateService.getRoundStatus(table.getId(), table.getCurrentRoundNo());
        return CasinoTableVO.builder()
                .tableId(table.getId())
                .tableCode(table.getTableCode())
                .tableName(table.getTableName())
                .gameType(table.getGameType())
                .minBet(table.getMinBet())
                .maxBet(table.getMaxBet())
                .dealerName(table.getDealerName())
                .currentRoundNo(table.getCurrentRoundNo())
                .onlinePlayers(table.getOnlinePlayers())
                .streamUrl(table.getStreamUrl())
                .status(table.getStatus())
                .statusDesc(status.getDesc())
                .roundStatus(roundStatus)
                .build();
    }

    private CasinoOrderVO toOrderVO(CasinoBetOrder order) {
        CasinoTable table = casinoTableMapper.selectById(order.getTableId());
        CasinoOrderStatus status = CasinoOrderStatus.fromCode(order.getStatus());
        return CasinoOrderVO.builder()
                .orderNo(order.getOrderNo())
                .tableId(order.getTableId())
                .tableName(table != null ? table.getTableName() : null)
                .roundNo(order.getRoundNo())
                .gameType(order.getGameType())
                .totalStake(order.getTotalStake())
                .winAmount(order.getWinAmount())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .displayStatus(CasinoOrderStatus.resolveDisplayStatus(order.getStatus(), order.getSettleResult()))
                .settleResult(order.getSettleResult())
                .betAreas(toBetAreaVOList(parseBetAreas(order.getBetAreas())))
                .createdAt(order.getCreatedAt())
                .settledAt(order.getSettledAt())
                .build();
    }

    private List<BetAreaVO> toBetAreaVOList(List<BetAreaDTO> areas) {
        return areas.stream().map(area -> BetAreaVO.builder()
                .area(area.getArea())
                .areaDesc(BetArea.fromCode(area.getArea()).getDesc())
                .amount(area.getAmount())
                .build()).collect(Collectors.toList());
    }

    private List<BetAreaDTO> parseBetAreas(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_ERROR, "下注数据解析失败");
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    private String buildGameResultJson(String winner) {
        Map<String, String> result = new HashMap<>();
        result.put("winner", winner);
        return toJson(result);
    }

    private void publishBetEvent(String orderNo, Long userId, Long tableId, String roundNo, BigDecimal stake) {
        CasinoMessage message = new CasinoMessage();
        message.setEventType("BET_PLACED");
        message.setBizNo(orderNo);
        message.setUserId(userId);
        message.setTableId(tableId);
        message.setRoundNo(roundNo);
        message.setAmount(stake);
        casinoMqProducer.publishBet(message);
    }

    private void publishResultEvent(Long tableId, String roundNo, String result, String callbackId) {
        CasinoMessage message = new CasinoMessage();
        message.setEventType("ROUND_RESULT");
        message.setTableId(tableId);
        message.setRoundNo(roundNo);
        message.setGameResult(result);
        message.setCallbackId(callbackId);
        casinoMqProducer.publishResult(message);
    }

    private void publishSettlementEvent(Long tableId, String roundNo) {
        CasinoMessage message = new CasinoMessage();
        message.setEventType("SETTLEMENT_DONE");
        message.setTableId(tableId);
        message.setRoundNo(roundNo);
        casinoMqProducer.publishSettlement(message);
    }

    private ResultCallbackVO successResponse() {
        return ResultCallbackVO.builder().code("SUCCESS").message("success").build();
    }
}
