package com.sportbet.slot.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.domain.dto.SessionCreateDTO;
import com.sportbet.slot.domain.dto.SpinDTO;
import com.sportbet.slot.domain.dto.SpinHistoryQueryDTO;
import com.sportbet.slot.domain.entity.SlotGame;
import com.sportbet.slot.domain.entity.SlotSession;
import com.sportbet.slot.domain.entity.SlotSpinRecord;
import com.sportbet.slot.domain.enums.SlotSessionStatus;
import com.sportbet.slot.domain.enums.SpinStatus;
import com.sportbet.slot.domain.vo.SpinResultVO;
import com.sportbet.slot.mapper.SlotGameMapper;
import com.sportbet.slot.mapper.SlotJackpotMapper;
import com.sportbet.slot.mapper.SlotSessionMapper;
import com.sportbet.slot.mapper.SlotSpinRecordMapper;
import com.sportbet.slot.mq.SlotMqProducer;
import com.sportbet.slot.properties.SlotProperties;
import com.sportbet.slot.service.impl.SlotServiceImpl;
import com.sportbet.slot.util.SlotSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SlotServiceTest {

    private static final String API_KEY = "sportbet-slot-result-secret";
    private static final Long USER_ID = 3001L;
    private static final Long SESSION_ID = 2001L;
    private static final Long GAME_ID = 1001L;
    private static final String SPIN_NO = "SP90001";

    @Mock
    private SlotGameMapper slotGameMapper;
    @Mock
    private SlotSessionMapper slotSessionMapper;
    @Mock
    private SlotSpinRecordMapper slotSpinRecordMapper;
    @Mock
    private SlotJackpotMapper slotJackpotMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private SlotIdempotentService idempotentService;
    @Mock
    private SlotMqProducer slotMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @InjectMocks
    private SlotServiceImpl slotService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private SlotProperties properties;
    private SlotGame game;
    private SlotSession session;

    @BeforeEach
    void setUp() {
        properties = new SlotProperties();
        properties.setApiKey(API_KEY);

        slotService = new SlotServiceImpl(
                slotGameMapper, slotSessionMapper, slotSpinRecordMapper, slotJackpotMapper,
                ledgerService, properties, idempotentService, slotMqProducer,
                snowflakeIdGenerator, objectMapper);

        game = buildGame();
        session = buildSession();
    }

    @Test
    void listGames_success() {
        when(slotGameMapper.selectList(any())).thenReturn(List.of(game));

        var result = slotService.listGames();

        assertEquals(1, result.size());
        assertEquals("Fortune Tiger", result.get(0).getGameName());
    }

    @Test
    void createSession_success() {
        SessionCreateDTO request = new SessionCreateDTO();
        request.setGameId(GAME_ID);

        when(slotGameMapper.selectById(GAME_ID)).thenReturn(game);
        when(slotSessionMapper.selectActiveByUserAndGame(USER_ID, GAME_ID)).thenReturn(null);
        when(snowflakeIdGenerator.nextId()).thenReturn(80001L, 80002L);
        doAnswer(inv -> {
            SlotSession s = inv.getArgument(0);
            s.setId(SESSION_ID);
            return 1;
        }).when(slotSessionMapper).insert(any(SlotSession.class));

        var result = slotService.createSession(USER_ID, request);

        assertNotNull(result.getSessionNo());
        verify(slotSessionMapper).insert(any(SlotSession.class));
    }

    @Test
    void spin_normal_success() {
        SpinDTO request = new SpinDTO();
        request.setSessionId(SESSION_ID);
        request.setBetAmount(new BigDecimal("10.0000"));

        when(idempotentService.getCachedSpin(USER_ID, null)).thenReturn(null);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectById(GAME_ID)).thenReturn(game);
        when(snowflakeIdGenerator.nextId()).thenReturn(90001L, 90002L);
        doAnswer(inv -> {
            SlotSpinRecord r = inv.getArgument(0);
            r.setId(10L);
            return 1;
        }).when(slotSpinRecordMapper).insert(any(SlotSpinRecord.class));
        when(ledgerService.withdraw(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(5001L).build());

        var result = slotService.spin(USER_ID, request);

        assertNotNull(result.getSpinNo());
        assertEquals(SpinStatus.PENDING.getCode(), result.getStatus());
        verify(ledgerService).withdraw(any(LedgerCommand.class));
        verify(slotMqProducer).publishSpin(any());
    }

    @Test
    void spin_freeSpin_noDebit() {
        session.setFreeSpinRemaining(3);
        SpinDTO request = new SpinDTO();
        request.setSessionId(SESSION_ID);
        request.setBetAmount(BigDecimal.ZERO);

        when(idempotentService.getCachedSpin(USER_ID, null)).thenReturn(null);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectById(GAME_ID)).thenReturn(game);
        when(snowflakeIdGenerator.nextId()).thenReturn(90003L, 90004L);
        doAnswer(inv -> {
            SlotSpinRecord r = inv.getArgument(0);
            r.setId(11L);
            return 1;
        }).when(slotSpinRecordMapper).insert(any(SlotSpinRecord.class));

        var result = slotService.spin(USER_ID, request);

        assertEquals(true, result.getFreeSpin());
        assertEquals(2, result.getFreeSpinRemaining());
        verify(ledgerService, never()).withdraw(any());
    }

    @Test
    void spin_balanceNotEnough() {
        SpinDTO request = new SpinDTO();
        request.setSessionId(SESSION_ID);
        request.setBetAmount(new BigDecimal("10.0000"));

        when(idempotentService.getCachedSpin(USER_ID, null)).thenReturn(null);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectById(GAME_ID)).thenReturn(game);
        when(snowflakeIdGenerator.nextId()).thenReturn(90005L, 90006L);
        doAnswer(inv -> {
            SlotSpinRecord r = inv.getArgument(0);
            r.setId(12L);
            return 1;
        }).when(slotSpinRecordMapper).insert(any(SlotSpinRecord.class));
        doThrow(new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH))
                .when(ledgerService).withdraw(any(LedgerCommand.class));

        BizException ex = assertThrows(BizException.class, () -> slotService.spin(USER_ID, request));
        assertEquals(ResultCodeEnum.BALANCE_NOT_ENOUGH.getCode(), ex.getCode());
    }

    @Test
    void spin_sessionExpired() {
        session.setExpiredAt(LocalDateTime.now().minusMinutes(1));
        SpinDTO request = new SpinDTO();
        request.setSessionId(SESSION_ID);
        request.setBetAmount(new BigDecimal("10.0000"));

        when(idempotentService.getCachedSpin(USER_ID, null)).thenReturn(null);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);

        BizException ex = assertThrows(BizException.class, () -> slotService.spin(USER_ID, request));
        assertEquals(ResultCodeEnum.SESSION_EXPIRED.getCode(), ex.getCode());
    }

    @Test
    void spin_duplicateIdempotent() {
        SpinDTO request = new SpinDTO();
        request.setSessionId(SESSION_ID);
        request.setIdempotentKey("IDEM-001");

        SpinResultVO cached = SpinResultVO.builder().spinNo("SP-CACHED").build();
        when(idempotentService.getCachedSpin(USER_ID, "IDEM-001")).thenReturn(cached);

        var result = slotService.spin(USER_ID, request);

        assertEquals("SP-CACHED", result.getSpinNo());
        verify(ledgerService, never()).withdraw(any());
    }

    @Test
    void settleSpin_win() {
        ResultCallbackDTO callback = buildCallback("NORMAL", new BigDecimal("50.0000"));
        SlotSpinRecord record = buildPendingRecord();

        when(slotSpinRecordMapper.selectBySpinNoForUpdate(SPIN_NO)).thenReturn(record);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectByIdForUpdate(GAME_ID)).thenReturn(game);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).build());

        slotService.settleSpin(callback);

        assertEquals(SpinStatus.SETTLED.getCode(), record.getStatus());
        assertEquals(new BigDecimal("50.0000"), record.getWinAmount());
        verify(ledgerService).recharge(any(LedgerCommand.class));
    }

    @Test
    void settleSpin_jackpot() {
        ResultCallbackDTO callback = buildCallback("JACKPOT", new BigDecimal("20.0000"));
        callback.setJackpotType("GRAND");
        callback.setJackpotAmount(new BigDecimal("10000.0000"));
        game.setJackpotPool(new BigDecimal("50000.0000"));
        SlotSpinRecord record = buildPendingRecord();

        when(slotSpinRecordMapper.selectBySpinNoForUpdate(SPIN_NO)).thenReturn(record);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectByIdForUpdate(GAME_ID)).thenReturn(game);
        when(slotJackpotMapper.selectBySpinId(10L)).thenReturn(null);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6002L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(70001L);

        slotService.settleSpin(callback);

        verify(ledgerService, org.mockito.Mockito.times(2)).recharge(any(LedgerCommand.class));
        verify(slotJackpotMapper).insert(any());
        assertEquals(SpinStatus.SETTLED.getCode(), record.getStatus());
    }

    @Test
    void settleSpin_freeSpinsAwarded() {
        ResultCallbackDTO callback = buildCallback("FREE_SPIN", BigDecimal.ZERO);
        callback.setFreeSpinsAwarded(5);
        SlotSpinRecord record = buildPendingRecord();

        when(slotSpinRecordMapper.selectBySpinNoForUpdate(SPIN_NO)).thenReturn(record);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectByIdForUpdate(GAME_ID)).thenReturn(game);

        slotService.settleSpin(callback);

        assertEquals(5, session.getFreeSpinRemaining());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void handleResultCallback_success() {
        ResultCallbackDTO callback = buildCallback("NORMAL", new BigDecimal("30.0000"));
        SlotSpinRecord record = buildPendingRecord();

        when(slotSpinRecordMapper.selectBySpinNo(SPIN_NO)).thenReturn(record);
        when(slotSpinRecordMapper.selectBySpinNoForUpdate(SPIN_NO)).thenReturn(record);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectByIdForUpdate(GAME_ID)).thenReturn(game);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6003L).build());

        var result = slotService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
    }

    @Test
    void handleResultCallback_duplicate() {
        ResultCallbackDTO callback = buildCallback("NORMAL", new BigDecimal("30.0000"));
        SlotSpinRecord record = buildPendingRecord();
        record.setStatus(SpinStatus.SETTLED.getCode());

        when(slotSpinRecordMapper.selectBySpinNo(SPIN_NO)).thenReturn(record);

        var result = slotService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void handleResultCallback_signError() {
        ResultCallbackDTO callback = buildCallback("NORMAL", new BigDecimal("30.0000"));
        callback.setSign("invalid");

        BizException ex = assertThrows(BizException.class, () -> slotService.handleResultCallback(callback));
        assertEquals(ResultCodeEnum.SIGN_VERIFY_FAILED.getCode(), ex.getCode());
    }

    @Test
    void settleSpin_ledgerFailRollback() {
        ResultCallbackDTO callback = buildCallback("NORMAL", new BigDecimal("50.0000"));
        SlotSpinRecord record = buildPendingRecord();

        when(slotSpinRecordMapper.selectBySpinNoForUpdate(SPIN_NO)).thenReturn(record);
        when(slotSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(session);
        when(slotGameMapper.selectByIdForUpdate(GAME_ID)).thenReturn(game);
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY))
                .when(ledgerService).recharge(any(LedgerCommand.class));

        assertThrows(BizException.class, () -> slotService.settleSpin(callback));
        verify(slotSpinRecordMapper, never()).updateById(any());
    }

    @Test
    void history_success() {
        SlotSpinRecord record = buildPendingRecord();
        record.setStatus(SpinStatus.SETTLED.getCode());
        Page<SlotSpinRecord> page = new Page<>(1, 10);
        page.setRecords(List.of(record));
        page.setTotal(1);

        when(slotSpinRecordMapper.selectPage(any(), any())).thenReturn(page);
        when(slotGameMapper.selectById(GAME_ID)).thenReturn(game);
        when(slotJackpotMapper.selectBySpinId(10L)).thenReturn(null);

        var result = slotService.history(USER_ID, new SpinHistoryQueryDTO());

        assertEquals(1, result.getTotal());
        assertEquals(SPIN_NO, result.getRecords().get(0).getSpinNo());
    }

    @Test
    void getSpinDetail_forbidden() {
        SlotSpinRecord record = buildPendingRecord();
        record.setUserId(9999L);
        when(slotSpinRecordMapper.selectBySpinNo(SPIN_NO)).thenReturn(record);

        BizException ex = assertThrows(BizException.class,
                () -> slotService.getSpinDetail(USER_ID, SPIN_NO));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    private SlotGame buildGame() {
        SlotGame g = new SlotGame();
        g.setId(GAME_ID);
        g.setProviderId(30001L);
        g.setGameCode("fortune-tiger");
        g.setGameName("Fortune Tiger");
        g.setGameType("SLOTS");
        g.setRtp(new BigDecimal("0.9600"));
        g.setMinBet(new BigDecimal("1.0000"));
        g.setMaxBet(new BigDecimal("500.0000"));
        g.setHasJackpot(1);
        g.setHasFreeSpin(1);
        g.setJackpotPool(new BigDecimal("100000.0000"));
        g.setStatus(1);
        return g;
    }

    private SlotSession buildSession() {
        SlotSession s = new SlotSession();
        s.setId(SESSION_ID);
        s.setSessionNo("SSN001");
        s.setUserId(USER_ID);
        s.setGameId(GAME_ID);
        s.setProviderId(30001L);
        s.setStatus(SlotSessionStatus.ACTIVE.getCode());
        s.setFreeSpinRemaining(0);
        s.setTotalBet(BigDecimal.ZERO);
        s.setTotalWin(BigDecimal.ZERO);
        s.setExpiredAt(LocalDateTime.now().plusHours(2));
        return s;
    }

    private SlotSpinRecord buildPendingRecord() {
        SlotSpinRecord record = new SlotSpinRecord();
        record.setId(10L);
        record.setSpinNo(SPIN_NO);
        record.setSessionId(SESSION_ID);
        record.setUserId(USER_ID);
        record.setGameId(GAME_ID);
        record.setBetAmount(new BigDecimal("10.0000"));
        record.setWinAmount(BigDecimal.ZERO);
        record.setIsFreeSpin(0);
        record.setStatus(SpinStatus.PENDING.getCode());
        record.setDebitLedgerId(5001L);
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private ResultCallbackDTO buildCallback(String result, BigDecimal winAmount) {
        ResultCallbackDTO dto = new ResultCallbackDTO();
        dto.setSessionId(SESSION_ID);
        dto.setSpinId(SPIN_NO);
        dto.setResult(result);
        dto.setWinAmount(winAmount);
        dto.setTimestamp("1718000000");
        String content = SlotSignUtil.buildSignContent(
                dto.getSessionId(), dto.getSpinId(), dto.getResult(),
                dto.getWinAmount(), dto.getTimestamp());
        dto.setSign(SlotSignUtil.sign(API_KEY, content));
        return dto;
    }
}
