package com.sportbet.casino.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.casino.domain.dto.BetAreaDTO;
import com.sportbet.casino.domain.dto.CasinoBetDTO;
import com.sportbet.casino.domain.dto.CasinoOrderQueryDTO;
import com.sportbet.casino.domain.dto.ResultCallbackDTO;
import com.sportbet.casino.domain.entity.CasinoBetOrder;
import com.sportbet.casino.domain.entity.CasinoSession;
import com.sportbet.casino.domain.entity.CasinoTable;
import com.sportbet.casino.domain.enums.CasinoOrderStatus;
import com.sportbet.casino.domain.enums.CasinoSessionStatus;
import com.sportbet.casino.domain.enums.CasinoSettleResult;
import com.sportbet.casino.domain.enums.TableRoundStatus;
import com.sportbet.casino.domain.enums.TableStatus;
import com.sportbet.casino.domain.vo.CasinoBetCreateVO;
import com.sportbet.casino.mapper.CasinoBetOrderMapper;
import com.sportbet.casino.mapper.CasinoSessionMapper;
import com.sportbet.casino.mapper.CasinoSettlementMapper;
import com.sportbet.casino.mapper.CasinoTableMapper;
import com.sportbet.casino.mq.CasinoMqProducer;
import com.sportbet.casino.properties.CasinoProperties;
import com.sportbet.casino.service.impl.CasinoServiceImpl;
import com.sportbet.casino.util.CasinoSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.SettleType;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CasinoServiceTest {

    private static final String API_KEY = "sportbet-casino-result-secret";
    private static final Long TABLE_ID = 1001L;
    private static final Long SESSION_ID = 2001L;
    private static final Long USER_ID = 3001L;
    private static final String ROUND_NO = "R20260001";

    @Mock
    private CasinoTableMapper casinoTableMapper;
    @Mock
    private CasinoSessionMapper casinoSessionMapper;
    @Mock
    private CasinoBetOrderMapper casinoBetOrderMapper;
    @Mock
    private CasinoSettlementMapper casinoSettlementMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private CasinoIdempotentService idempotentService;
    @Mock
    private CasinoRoundStateService roundStateService;
    @Mock
    private CasinoMqProducer casinoMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @InjectMocks
    private CasinoServiceImpl casinoService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CasinoProperties properties;
    private CasinoTable openTable;
    private CasinoSession activeSession;

    @BeforeEach
    void setUp() {
        properties = new CasinoProperties();
        properties.setApiKey(API_KEY);

        casinoService = new CasinoServiceImpl(
                casinoTableMapper, casinoSessionMapper, casinoBetOrderMapper, casinoSettlementMapper,
                ledgerService, properties, idempotentService, roundStateService, casinoMqProducer,
                snowflakeIdGenerator, objectMapper);

        openTable = buildTable(TableStatus.OPEN.getCode());
        activeSession = buildSession();
    }

    @Test
    void listTables_success() {
        when(casinoTableMapper.selectList(any())).thenReturn(List.of(openTable));
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());

        var result = casinoService.listTables();

        assertEquals(1, result.size());
        assertEquals("百家乐A桌", result.get(0).getTableName());
    }

    @Test
    void getSession_existing() {
        when(casinoTableMapper.selectById(TABLE_ID)).thenReturn(openTable);
        when(casinoSessionMapper.selectActiveByUserAndTable(USER_ID, TABLE_ID)).thenReturn(activeSession);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());

        var result = casinoService.getSession(USER_ID, TABLE_ID, "127.0.0.1");

        assertEquals(SESSION_ID, result.getSessionId());
        assertEquals(ROUND_NO, result.getCurrentRoundNo());
    }

    @Test
    void getSession_createNew() {
        openTable.setCurrentRoundNo(null);
        when(casinoTableMapper.selectById(TABLE_ID)).thenReturn(openTable);
        when(casinoSessionMapper.selectActiveByUserAndTable(USER_ID, TABLE_ID)).thenReturn(null);
        when(snowflakeIdGenerator.nextId()).thenReturn(60001L, 60002L);
        doAnswer(inv -> {
            CasinoSession session = inv.getArgument(0);
            session.setId(SESSION_ID);
            return 1;
        }).when(casinoSessionMapper).insert(any(CasinoSession.class));

        var result = casinoService.getSession(USER_ID, TABLE_ID, "127.0.0.1");

        assertNotNull(result.getSessionId());
        verify(casinoSessionMapper).insert(any(CasinoSession.class));
    }

    @Test
    void listOrders_success() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");
        Page<CasinoBetOrder> page = new Page<>(1, 10);
        page.setRecords(List.of(order));
        page.setTotal(1);
        when(casinoBetOrderMapper.selectPage(any(), any())).thenReturn(page);
        when(casinoTableMapper.selectById(TABLE_ID)).thenReturn(openTable);

        var result = casinoService.listOrders(USER_ID, new CasinoOrderQueryDTO());

        assertEquals(1, result.getTotal());
        assertEquals("CO90001", result.getRecords().get(0).getOrderNo());
    }

    @Test
    void getOrderDetail_success() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");
        when(casinoBetOrderMapper.selectByOrderNo(order.getOrderNo())).thenReturn(order);
        when(casinoTableMapper.selectById(TABLE_ID)).thenReturn(openTable);

        var result = casinoService.getOrderDetail(USER_ID, order.getOrderNo());

        assertEquals(order.getOrderNo(), result.getOrderNo());
        assertEquals(1, result.getBetAreas().size());
    }

    @Test
    void placeBet_success() throws Exception {
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("100.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());
        when(casinoSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(activeSession);
        when(casinoBetOrderMapper.selectByUserTableRound(USER_ID, TABLE_ID, ROUND_NO)).thenReturn(null);
        when(snowflakeIdGenerator.nextId()).thenReturn(90001L);
        doAnswer(inv -> {
            CasinoBetOrder order = inv.getArgument(0);
            order.setId(10L);
            return 1;
        }).when(casinoBetOrderMapper).insert(any(CasinoBetOrder.class));
        when(ledgerService.freeze(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(5001L).build());

        var result = casinoService.placeBet(USER_ID, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertEquals(CasinoOrderStatus.FROZEN.getCode(), result.getStatus());
        verify(ledgerService).freeze(any(LedgerCommand.class));
        verify(casinoMqProducer).publishBet(any());
    }

    @Test
    void placeBet_balanceNotEnough() {
        CasinoBetDTO request = buildBetRequest("PLAYER", new BigDecimal("100.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());
        when(casinoSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(activeSession);
        when(casinoBetOrderMapper.selectByUserTableRound(USER_ID, TABLE_ID, ROUND_NO)).thenReturn(null);
        when(snowflakeIdGenerator.nextId()).thenReturn(90002L);
        doAnswer(inv -> {
            CasinoBetOrder order = inv.getArgument(0);
            order.setId(11L);
            return 1;
        }).when(casinoBetOrderMapper).insert(any(CasinoBetOrder.class));
        doThrow(new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH))
                .when(ledgerService).freeze(any(LedgerCommand.class));

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.BALANCE_NOT_ENOUGH.getCode(), ex.getCode());
    }

    @Test
    void placeBet_tableClosed() {
        openTable.setStatus(TableStatus.CLOSED.getCode());
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("100.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.TABLE_CLOSED.getCode(), ex.getCode());
    }

    @Test
    void placeBet_bettingClosed() {
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("100.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.DRAWING.getCode());

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.ORDER_STATUS_ERROR.getCode(), ex.getCode());
    }

    @Test
    void placeBet_areaLimitExceeded() {
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("6000.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());
        when(casinoSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(activeSession);
        when(casinoBetOrderMapper.selectByUserTableRound(USER_ID, TABLE_ID, ROUND_NO)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.AREA_LIMIT_EXCEEDED.getCode(), ex.getCode());
    }

    @Test
    void placeBet_duplicateBet() {
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("100.0000"));

        when(idempotentService.getCachedBet(USER_ID, null)).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(roundStateService.getRoundStatus(TABLE_ID, ROUND_NO)).thenReturn(TableRoundStatus.BETTING.getCode());
        when(casinoSessionMapper.selectByIdForUpdate(SESSION_ID)).thenReturn(activeSession);
        when(casinoBetOrderMapper.selectByUserTableRound(USER_ID, TABLE_ID, ROUND_NO)).thenReturn(new CasinoBetOrder());

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.placeBet(USER_ID, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.DUPLICATE_OPERATION.getCode(), ex.getCode());
    }

    @Test
    void placeBet_duplicateIdempotent() {
        CasinoBetDTO request = buildBetRequest("BANKER", new BigDecimal("100.0000"));
        request.setIdempotentKey("IDEM-001");

        CasinoBetCreateVO cached = CasinoBetCreateVO.builder().orderNo("CO-CACHED").build();
        when(idempotentService.getCachedBet(USER_ID, "IDEM-001")).thenReturn(cached);

        var result = casinoService.placeBet(USER_ID, "127.0.0.1", request);

        assertEquals("CO-CACHED", result.getOrderNo());
        verify(ledgerService, never()).freeze(any());
    }

    @Test
    void settleByRound_bankerWin() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(80001L);

        casinoService.settleByRound(TABLE_ID, ROUND_NO, "BANKER", "CB-001");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.WIN, captor.getValue().getSettleType());
        assertEquals(new BigDecimal("195.0000"), captor.getValue().getWinAmount());
        assertEquals(CasinoSettleResult.WIN.getCode(), order.getSettleResult());
    }

    @Test
    void settleByRound_playerWin() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("PLAYER", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6002L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(80002L);

        casinoService.settleByRound(TABLE_ID, ROUND_NO, "PLAYER", "CB-002");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.WIN, captor.getValue().getSettleType());
        assertEquals(new BigDecimal("200.0000"), captor.getValue().getWinAmount());
    }

    @Test
    void settleByRound_tiePush() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6003L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(80003L);

        casinoService.settleByRound(TABLE_ID, ROUND_NO, "TIE", "CB-003");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.PUSH, captor.getValue().getSettleType());
        assertEquals(CasinoSettleResult.PUSH.getCode(), order.getSettleResult());
    }

    @Test
    void settleByRound_tieWin() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("TIE", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6004L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(80004L);

        casinoService.settleByRound(TABLE_ID, ROUND_NO, "TIE", "CB-004");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.WIN, captor.getValue().getSettleType());
        assertEquals(new BigDecimal("900.0000"), captor.getValue().getWinAmount());
        assertEquals(CasinoSettleResult.WIN.getCode(), order.getSettleResult());
    }

    @Test
    void handleResultCallback_success() {
        ResultCallbackDTO callback = buildResultCallback("BANKER");

        when(casinoSettlementMapper.selectByCallbackId(anyString())).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);
        when(snowflakeIdGenerator.nextId()).thenReturn(70001L);

        var result = casinoService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(casinoMqProducer).publishResult(any());
        verify(roundStateService, org.mockito.Mockito.times(2))
                .setRoundStatus(anyLong(), anyString(), any(TableRoundStatus.class));
        verify(casinoTableMapper).updateById(any(CasinoTable.class));
    }

    @Test
    void handleResultCallback_duplicate() {
        ResultCallbackDTO callback = buildResultCallback("BANKER");
        com.sportbet.casino.domain.entity.CasinoSettlement settled =
                new com.sportbet.casino.domain.entity.CasinoSettlement();
        settled.setStatus(1);

        when(casinoSettlementMapper.selectByCallbackId(TABLE_ID + ":" + ROUND_NO + ":BANKER")).thenReturn(settled);

        var result = casinoService.handleResultCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(casinoMqProducer, never()).publishResult(any());
    }

    @Test
    void handleResultCallback_signError() {
        ResultCallbackDTO callback = buildResultCallback("BANKER");
        callback.setSign("invalid");

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.handleResultCallback(callback));
        assertEquals(ResultCodeEnum.SIGN_VERIFY_FAILED.getCode(), ex.getCode());
    }

    @Test
    void settleByRound_lose() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6005L).build());
        when(snowflakeIdGenerator.nextId()).thenReturn(80005L);

        casinoService.settleByRound(TABLE_ID, ROUND_NO, "PLAYER", "CB-LOSE");

        ArgumentCaptor<LedgerCommand> captor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).settle(captor.capture());
        assertEquals(SettleType.LOSE, captor.getValue().getSettleType());
        assertEquals(CasinoSettleResult.LOSE.getCode(), order.getSettleResult());
    }

    @Test
    void getOrderDetail_forbidden() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");
        order.setUserId(9999L);
        when(casinoBetOrderMapper.selectByOrderNo(order.getOrderNo())).thenReturn(order);

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.getOrderDetail(USER_ID, order.getOrderNo()));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void getSession_tableClosed() {
        openTable.setStatus(TableStatus.CLOSED.getCode());
        when(casinoTableMapper.selectById(TABLE_ID)).thenReturn(openTable);

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.getSession(USER_ID, TABLE_ID, "127.0.0.1"));
        assertEquals(ResultCodeEnum.TABLE_CLOSED.getCode(), ex.getCode());
    }

    @Test
    void handleResultCallback_roundMismatch() {
        ResultCallbackDTO callback = new ResultCallbackDTO();
        callback.setTableId(TABLE_ID);
        callback.setSessionNo("R-OTHER");
        callback.setResult("BANKER");
        callback.setTimestamp("1718000000");
        String content = CasinoSignUtil.buildSignContent(
                callback.getTableId(), callback.getSessionNo(), callback.getResult(), callback.getTimestamp());
        callback.setSign(CasinoSignUtil.sign(API_KEY, content));

        when(casinoSettlementMapper.selectByCallbackId(anyString())).thenReturn(null);
        when(casinoTableMapper.selectByIdForUpdate(TABLE_ID)).thenReturn(openTable);

        BizException ex = assertThrows(BizException.class,
                () -> casinoService.handleResultCallback(callback));
        assertEquals(ResultCodeEnum.ROUND_NO_ERROR.getCode(), ex.getCode());
    }

    @Test
    void settleByRound_ledgerFailRollback() throws Exception {
        CasinoBetOrder order = buildFrozenOrder("BANKER", "100.0000");

        when(casinoBetOrderMapper.selectUnsettledByTableAndRound(TABLE_ID, ROUND_NO)).thenReturn(List.of(order));
        when(casinoBetOrderMapper.selectByOrderNoForUpdate(order.getOrderNo())).thenReturn(order);
        when(casinoSettlementMapper.selectByOrderNo(order.getOrderNo())).thenReturn(null);
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY))
                .when(ledgerService).settle(any(LedgerCommand.class));

        assertThrows(BizException.class,
                () -> casinoService.settleByRound(TABLE_ID, ROUND_NO, "BANKER", "CB-FAIL"));
        verify(casinoBetOrderMapper, never()).updateById(any());
    }

    private CasinoBetDTO buildBetRequest(String area, BigDecimal amount) {
        CasinoBetDTO request = new CasinoBetDTO();
        request.setTableId(TABLE_ID);
        request.setSessionId(SESSION_ID);
        BetAreaDTO betArea = new BetAreaDTO();
        betArea.setArea(area);
        betArea.setAmount(amount);
        request.setBetAreas(List.of(betArea));
        return request;
    }

    private CasinoTable buildTable(int status) {
        CasinoTable table = new CasinoTable();
        table.setId(TABLE_ID);
        table.setProviderId(1L);
        table.setTableCode("BAC-01");
        table.setTableName("百家乐A桌");
        table.setGameType("BACCARAT");
        table.setMinBet(new BigDecimal("10.0000"));
        table.setMaxBet(new BigDecimal("5000.0000"));
        table.setBetLimitJson("{\"BANKER\":{\"min\":10,\"max\":5000},\"PLAYER\":{\"min\":10,\"max\":5000},\"TIE\":{\"min\":10,\"max\":500}}");
        table.setCurrentRoundNo(ROUND_NO);
        table.setStatus(status);
        return table;
    }

    private CasinoSession buildSession() {
        CasinoSession session = new CasinoSession();
        session.setId(SESSION_ID);
        session.setSessionNo("CSN001");
        session.setUserId(USER_ID);
        session.setTableId(TABLE_ID);
        session.setProviderId(1L);
        session.setStatus(CasinoSessionStatus.ACTIVE.getCode());
        session.setExpiredAt(LocalDateTime.now().plusHours(2));
        return session;
    }

    private CasinoBetOrder buildFrozenOrder(String area, String amount) throws Exception {
        BetAreaDTO betArea = new BetAreaDTO();
        betArea.setArea(area);
        betArea.setAmount(new BigDecimal(amount));
        String betAreasJson = objectMapper.writeValueAsString(List.of(betArea));

        CasinoBetOrder order = new CasinoBetOrder();
        order.setId(20L);
        order.setOrderNo("CO90001");
        order.setSessionId(SESSION_ID);
        order.setUserId(USER_ID);
        order.setTableId(TABLE_ID);
        order.setProviderId(1L);
        order.setRoundNo(ROUND_NO);
        order.setGameType("BACCARAT");
        order.setBetAreas(betAreasJson);
        order.setTotalStake(new BigDecimal(amount));
        order.setStatus(CasinoOrderStatus.FROZEN.getCode());
        order.setFreezeLedgerId(5001L);
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }

    private ResultCallbackDTO buildResultCallback(String result) {
        ResultCallbackDTO dto = new ResultCallbackDTO();
        dto.setTableId(TABLE_ID);
        dto.setSessionNo(ROUND_NO);
        dto.setResult(result);
        dto.setTimestamp("1718000000");
        String content = CasinoSignUtil.buildSignContent(
                dto.getTableId(), dto.getSessionNo(), dto.getResult(), dto.getTimestamp());
        dto.setSign(CasinoSignUtil.sign(API_KEY, content));
        return dto;
    }
}
