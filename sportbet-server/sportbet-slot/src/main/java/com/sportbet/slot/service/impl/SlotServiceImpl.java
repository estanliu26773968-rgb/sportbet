package com.sportbet.slot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.domain.dto.SessionCreateDTO;
import com.sportbet.slot.domain.dto.SpinDTO;
import com.sportbet.slot.domain.dto.SpinHistoryQueryDTO;
import com.sportbet.slot.domain.entity.SlotGame;
import com.sportbet.slot.domain.entity.SlotJackpot;
import com.sportbet.slot.domain.entity.SlotSession;
import com.sportbet.slot.domain.entity.SlotSpinRecord;
import com.sportbet.slot.domain.enums.JackpotStatus;
import com.sportbet.slot.domain.enums.JackpotType;
import com.sportbet.slot.domain.enums.SlotProvider;
import com.sportbet.slot.domain.enums.SlotSessionStatus;
import com.sportbet.slot.domain.enums.SpinResultType;
import com.sportbet.slot.domain.enums.SpinStatus;
import com.sportbet.slot.domain.vo.ResultCallbackVO;
import com.sportbet.slot.domain.vo.SlotGameVO;
import com.sportbet.slot.domain.vo.SlotSessionVO;
import com.sportbet.slot.domain.vo.SpinDetailVO;
import com.sportbet.slot.domain.vo.SpinResultVO;
import com.sportbet.slot.mapper.SlotGameMapper;
import com.sportbet.slot.mapper.SlotJackpotMapper;
import com.sportbet.slot.mapper.SlotSessionMapper;
import com.sportbet.slot.mapper.SlotSpinRecordMapper;
import com.sportbet.slot.mq.SlotMessage;
import com.sportbet.slot.mq.SlotMqProducer;
import com.sportbet.slot.properties.SlotProperties;
import com.sportbet.slot.service.SlotIdempotentService;
import com.sportbet.slot.service.SlotService;
import com.sportbet.slot.util.SlotSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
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
public class SlotServiceImpl implements SlotService {

    private final SlotGameMapper slotGameMapper;
    private final SlotSessionMapper slotSessionMapper;
    private final SlotSpinRecordMapper slotSpinRecordMapper;
    private final SlotJackpotMapper slotJackpotMapper;
    private final LedgerService ledgerService;
    private final SlotProperties slotProperties;
    private final SlotIdempotentService idempotentService;
    private final SlotMqProducer slotMqProducer;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public SlotServiceImpl(SlotGameMapper slotGameMapper,
                           SlotSessionMapper slotSessionMapper,
                           SlotSpinRecordMapper slotSpinRecordMapper,
                           SlotJackpotMapper slotJackpotMapper,
                           LedgerService ledgerService,
                           SlotProperties slotProperties,
                           SlotIdempotentService idempotentService,
                           SlotMqProducer slotMqProducer,
                           SnowflakeIdGenerator snowflakeIdGenerator,
                           ObjectMapper objectMapper) {
        this.slotGameMapper = slotGameMapper;
        this.slotSessionMapper = slotSessionMapper;
        this.slotSpinRecordMapper = slotSpinRecordMapper;
        this.slotJackpotMapper = slotJackpotMapper;
        this.ledgerService = ledgerService;
        this.slotProperties = slotProperties;
        this.idempotentService = idempotentService;
        this.slotMqProducer = slotMqProducer;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<SlotGameVO> listGames() {
        LambdaQueryWrapper<SlotGame> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SlotGame::getStatus, 1);
        wrapper.orderByAsc(SlotGame::getSortOrder);
        return slotGameMapper.selectList(wrapper).stream()
                .map(this::toGameVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SlotSessionVO createSession(Long userId, SessionCreateDTO request) {
        SlotGame game = slotGameMapper.selectById(request.getGameId());
        if (game == null || game.getStatus() != 1) {
            throw new BizException(ResultCodeEnum.GAME_OFFLINE);
        }

        SlotSession existing = slotSessionMapper.selectActiveByUserAndGame(userId, game.getId());
        if (existing != null && existing.getExpiredAt().isAfter(LocalDateTime.now())) {
            return toSessionVO(existing, game);
        }

        SlotSession session = new SlotSession();
        session.setSessionNo("SSN" + snowflakeIdGenerator.nextId());
        session.setUserId(userId);
        session.setGameId(game.getId());
        session.setProviderId(game.getProviderId());
        session.setStatus(SlotSessionStatus.ACTIVE.getCode());
        session.setProviderSessionToken("PG-" + snowflakeIdGenerator.nextId());
        session.setFreeSpinRemaining(0);
        session.setTotalBet(BigDecimal.ZERO);
        session.setTotalWin(BigDecimal.ZERO);
        session.setStartedAt(LocalDateTime.now());
        session.setExpiredAt(LocalDateTime.now().plusMinutes(slotProperties.getSessionExpireMinutes()));
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        slotSessionMapper.insert(session);
        return toSessionVO(session, game);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SpinResultVO spin(Long userId, SpinDTO request) {
        SpinResultVO cached = idempotentService.getCachedSpin(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        SlotSession session = slotSessionMapper.selectByIdForUpdate(request.getSessionId());
        validateSession(session, userId);

        SlotGame game = slotGameMapper.selectById(session.getGameId());
        if (game == null || game.getStatus() != 1) {
            throw new BizException(ResultCodeEnum.GAME_OFFLINE);
        }

        boolean isFreeSpin = session.getFreeSpinRemaining() != null && session.getFreeSpinRemaining() > 0;
        BigDecimal betAmount = isFreeSpin ? BigDecimal.ZERO
                : normalizeBet(request.getBetAmount(), game);

        if (!isFreeSpin) {
            validateBetAmount(betAmount, game);
        }

        String spinNo = "SP" + snowflakeIdGenerator.nextId();
        String providerTxId = "PGTX" + snowflakeIdGenerator.nextId();

        SlotSpinRecord record = new SlotSpinRecord();
        record.setSpinNo(spinNo);
        record.setSessionId(session.getId());
        record.setUserId(userId);
        record.setGameId(game.getId());
        record.setBetAmount(betAmount);
        record.setWinAmount(BigDecimal.ZERO);
        record.setIsFreeSpin(isFreeSpin ? 1 : 0);
        record.setStatus(SpinStatus.PENDING.getCode());
        record.setProviderTransactionId(providerTxId);
        record.setCreatedAt(LocalDateTime.now());

        if (isFreeSpin) {
            session.setFreeSpinRemaining(session.getFreeSpinRemaining() - 1);
            record.setFreeSpinRemaining(session.getFreeSpinRemaining());
        } else {
            LedgerCommand debitCmd = buildLedgerCommand(userId, spinNo, betAmount,
                    "SLOT:DEBIT:" + spinNo, LedgerBizType.SLOT_SPIN);
            LedgerResult debitResult = ledgerService.withdraw(debitCmd);
            record.setDebitLedgerId(debitResult.getLedgerId());
            session.setTotalBet(session.getTotalBet().add(betAmount));
        }

        try {
            slotSpinRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复Spin");
        }

        session.setUpdatedAt(LocalDateTime.now());
        slotSessionMapper.updateById(session);

        publishSpinEvent(spinNo, userId, session.getId(), betAmount);
        publishResultEvent(session.getId(), spinNo, providerTxId);

        SpinResultVO result = SpinResultVO.builder()
                .spinNo(spinNo)
                .betAmount(betAmount)
                .winAmount(BigDecimal.ZERO)
                .freeSpin(isFreeSpin)
                .freeSpinRemaining(session.getFreeSpinRemaining())
                .status(SpinStatus.PENDING.getCode())
                .statusDesc(SpinStatus.PENDING.getDesc())
                .displayStatus(SpinStatus.resolveDisplayStatus(SpinStatus.PENDING.getCode(), BigDecimal.ZERO))
                .build();
        idempotentService.cacheSpin(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    public PageResult<SpinDetailVO> history(Long userId, SpinHistoryQueryDTO query) {
        LambdaQueryWrapper<SlotSpinRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SlotSpinRecord::getUserId, userId);
        if (query.getGameId() != null) {
            wrapper.eq(SlotSpinRecord::getGameId, query.getGameId());
        }
        wrapper.orderByDesc(SlotSpinRecord::getCreatedAt);
        Page<SlotSpinRecord> page = slotSpinRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<SpinDetailVO> records = page.getRecords().stream()
                .map(this::toSpinDetail)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public SpinDetailVO getSpinDetail(Long userId, String spinNo) {
        SlotSpinRecord record = slotSpinRecordMapper.selectBySpinNo(spinNo);
        if (record == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!record.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        return toSpinDetail(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCallbackVO handleResultCallback(ResultCallbackDTO request) {
        verifySign(request);
        SlotSpinRecord record = slotSpinRecordMapper.selectBySpinNo(request.getSpinId());
        if (record != null && record.getStatus() == SpinStatus.SETTLED.getCode()) {
            return successResponse();
        }
        settleSpin(request);
        return successResponse();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleSpin(ResultCallbackDTO request) {
        SlotSpinRecord record = slotSpinRecordMapper.selectBySpinNoForUpdate(request.getSpinId());
        if (record == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (record.getStatus() == SpinStatus.SETTLED.getCode()) {
            return;
        }
        if (!record.getSessionId().equals(request.getSessionId())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "Session不匹配");
        }

        SlotSession session = slotSessionMapper.selectByIdForUpdate(record.getSessionId());
        SlotGame game = slotGameMapper.selectByIdForUpdate(record.getGameId());

        BigDecimal winAmount = request.getWinAmount() == null
                ? BigDecimal.ZERO : request.getWinAmount().setScale(4, RoundingMode.HALF_UP);
        SpinResultType resultType = SpinResultType.fromCode(request.getResult());

        if (winAmount.compareTo(BigDecimal.ZERO) > 0) {
            LedgerCommand creditCmd = buildLedgerCommand(record.getUserId(), record.getSpinNo(), winAmount,
                    "SLOT:CREDIT:" + record.getSpinNo(), LedgerBizType.SLOT_REWARD);
            LedgerResult creditResult = ledgerService.recharge(creditCmd);
            record.setWinLedgerId(creditResult.getLedgerId());
            session.setTotalWin(session.getTotalWin().add(winAmount));
        }

        if (resultType == SpinResultType.JACKPOT && request.getJackpotAmount() != null
                && request.getJackpotAmount().compareTo(BigDecimal.ZERO) > 0) {
            payJackpot(record, game, session, request);
        }

        if (request.getFreeSpinsAwarded() != null && request.getFreeSpinsAwarded() > 0) {
            int remaining = session.getFreeSpinRemaining() == null ? 0 : session.getFreeSpinRemaining();
            session.setFreeSpinRemaining(remaining + request.getFreeSpinsAwarded());
            record.setFreeSpinRemaining(session.getFreeSpinRemaining());
        }

        record.setWinAmount(winAmount);
        record.setResultSymbols(buildResultSymbols(request));
        record.setStatus(SpinStatus.SETTLED.getCode());
        slotSpinRecordMapper.updateById(record);

        session.setUpdatedAt(LocalDateTime.now());
        slotSessionMapper.updateById(session);

        publishSettlementEvent(record.getSpinNo(), record.getSessionId());
    }

    private void payJackpot(SlotSpinRecord record, SlotGame game, SlotSession session, ResultCallbackDTO request) {
        if (slotJackpotMapper.selectBySpinId(record.getId()) != null) {
            return;
        }
        BigDecimal jackpotAmount = request.getJackpotAmount().setScale(4, RoundingMode.HALF_UP);
        BigDecimal poolBefore = game.getJackpotPool() == null ? BigDecimal.ZERO : game.getJackpotPool();
        BigDecimal poolAfter = poolBefore.subtract(jackpotAmount).max(BigDecimal.ZERO);

        LedgerCommand jackpotCmd = buildLedgerCommand(record.getUserId(), record.getSpinNo(), jackpotAmount,
                "SLOT:JACKPOT:" + record.getSpinNo(), LedgerBizType.SLOT_REWARD);
        LedgerResult jackpotResult = ledgerService.recharge(jackpotCmd);

        SlotJackpot jackpot = new SlotJackpot();
        jackpot.setJackpotNo("JP" + snowflakeIdGenerator.nextId());
        jackpot.setGameId(game.getId());
        jackpot.setUserId(record.getUserId());
        jackpot.setSpinId(record.getId());
        jackpot.setJackpotType(request.getJackpotType() != null ? request.getJackpotType() : JackpotType.GRAND.getCode());
        jackpot.setJackpotAmount(jackpotAmount);
        jackpot.setPoolBefore(poolBefore);
        jackpot.setPoolAfter(poolAfter);
        jackpot.setStatus(JackpotStatus.PAID.getCode());
        jackpot.setLedgerId(jackpotResult.getLedgerId());
        jackpot.setCreatedAt(LocalDateTime.now());
        jackpot.setPaidAt(LocalDateTime.now());
        try {
            slotJackpotMapper.insert(jackpot);
        } catch (DuplicateKeyException ignored) {
            return;
        }

        game.setJackpotPool(poolAfter);
        game.setUpdatedAt(LocalDateTime.now());
        slotGameMapper.updateById(game);

        session.setTotalWin(session.getTotalWin().add(jackpotAmount));
        record.setWinAmount(record.getWinAmount().add(jackpotAmount));
    }

    private void validateSession(SlotSession session, Long userId) {
        if (session == null) {
            throw new BizException(ResultCodeEnum.SESSION_EXPIRED);
        }
        if (!session.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        if (session.getStatus() != SlotSessionStatus.ACTIVE.getCode()
                || session.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCodeEnum.SESSION_EXPIRED);
        }
    }

    private void validateBetAmount(BigDecimal betAmount, SlotGame game) {
        if (betAmount.compareTo(game.getMinBet()) < 0 || betAmount.compareTo(game.getMaxBet()) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED);
        }
    }

    private BigDecimal normalizeBet(BigDecimal betAmount, SlotGame game) {
        if (betAmount == null || betAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return game.getMinBet();
        }
        return betAmount.setScale(4, RoundingMode.HALF_UP);
    }

    private void verifySign(ResultCallbackDTO request) {
        String content = SlotSignUtil.buildSignContent(
                request.getSessionId(), request.getSpinId(), request.getResult(),
                request.getWinAmount(), request.getTimestamp());
        if (!SlotSignUtil.verify(slotProperties.getApiKey(), content, request.getSign())) {
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
    }

    private LedgerCommand buildLedgerCommand(Long userId, String bizOrderNo, BigDecimal amount,
                                             String idempotentKey, LedgerBizType bizType) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(userId);
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(bizType);
        command.setBizOrderNo(bizOrderNo);
        command.setAmount(amount);
        return command;
    }

    private SlotGameVO toGameVO(SlotGame game) {
        return SlotGameVO.builder()
                .gameId(game.getId())
                .gameCode(game.getGameCode())
                .gameName(game.getGameName())
                .gameType(game.getGameType())
                .providerCode(SlotProvider.PG_SOFT.getCode())
                .rtp(game.getRtp())
                .minBet(game.getMinBet())
                .maxBet(game.getMaxBet())
                .hasJackpot(game.getHasJackpot() != null && game.getHasJackpot() == 1)
                .hasFreeSpin(game.getHasFreeSpin() != null && game.getHasFreeSpin() == 1)
                .jackpotPool(game.getJackpotPool())
                .thumbnailUrl(game.getThumbnailUrl())
                .build();
    }

    private SlotSessionVO toSessionVO(SlotSession session, SlotGame game) {
        return SlotSessionVO.builder()
                .sessionId(session.getId())
                .sessionNo(session.getSessionNo())
                .gameId(session.getGameId())
                .gameName(game.getGameName())
                .freeSpinRemaining(session.getFreeSpinRemaining())
                .providerSessionToken(session.getProviderSessionToken())
                .expiredAt(session.getExpiredAt())
                .build();
    }

    private SpinDetailVO toSpinDetail(SlotSpinRecord record) {
        SlotGame game = slotGameMapper.selectById(record.getGameId());
        SlotJackpot jackpot = slotJackpotMapper.selectBySpinId(record.getId());
        SpinStatus status = SpinStatus.fromCode(record.getStatus());
        return SpinDetailVO.builder()
                .spinNo(record.getSpinNo())
                .gameId(record.getGameId())
                .gameName(game != null ? game.getGameName() : null)
                .betAmount(record.getBetAmount())
                .winAmount(record.getWinAmount())
                .freeSpin(record.getIsFreeSpin() != null && record.getIsFreeSpin() == 1)
                .freeSpinRemaining(record.getFreeSpinRemaining())
                .resultSymbols(record.getResultSymbols())
                .status(record.getStatus())
                .statusDesc(status.getDesc())
                .displayStatus(SpinStatus.resolveDisplayStatus(record.getStatus(), record.getWinAmount()))
                .jackpotType(jackpot != null ? jackpot.getJackpotType() : null)
                .jackpotAmount(jackpot != null ? jackpot.getJackpotAmount() : null)
                .createdAt(record.getCreatedAt())
                .build();
    }

    private String buildResultSymbols(ResultCallbackDTO request) {
        Map<String, Object> symbols = new HashMap<>();
        symbols.put("result", request.getResult());
        symbols.put("winAmount", request.getWinAmount());
        if (request.getJackpotType() != null) {
            symbols.put("jackpotType", request.getJackpotType());
        }
        try {
            return objectMapper.writeValueAsString(symbols);
        } catch (Exception ex) {
            return request.getResult();
        }
    }

    private void publishSpinEvent(String spinNo, Long userId, Long sessionId, BigDecimal betAmount) {
        SlotMessage message = new SlotMessage();
        message.setEventType("SPIN");
        message.setBizNo(spinNo);
        message.setUserId(userId);
        message.setSessionId(sessionId);
        message.setAmount(betAmount);
        slotMqProducer.publishSpin(message);
    }

    private void publishResultEvent(Long sessionId, String spinNo, String providerTxId) {
        SlotMessage message = new SlotMessage();
        message.setEventType("RESULT_PENDING");
        message.setSessionId(sessionId);
        message.setSpinNo(spinNo);
        message.setProviderTxId(providerTxId);
        slotMqProducer.publishResult(message);
    }

    private void publishSettlementEvent(String spinNo, Long sessionId) {
        SlotMessage message = new SlotMessage();
        message.setEventType("SETTLEMENT_DONE");
        message.setBizNo(spinNo);
        message.setSessionId(sessionId);
        slotMqProducer.publishSettlement(message);
    }

    private ResultCallbackVO successResponse() {
        return ResultCallbackVO.builder().code("SUCCESS").message("success").build();
    }
}
