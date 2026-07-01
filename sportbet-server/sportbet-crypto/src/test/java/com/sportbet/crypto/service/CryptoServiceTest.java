package com.sportbet.crypto.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.crypto.domain.dto.CryptoHistoryQueryDTO;
import com.sportbet.crypto.domain.dto.CryptoMockRechargeDTO;
import com.sportbet.crypto.domain.dto.CryptoRechargeCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawDTO;
import com.sportbet.crypto.domain.entity.CryptoAddress;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import com.sportbet.crypto.domain.enums.CryptoRechargeStatus;
import com.sportbet.crypto.domain.enums.CryptoWithdrawStatus;
import com.sportbet.crypto.mapper.BlockchainTxMapper;
import com.sportbet.crypto.mapper.CryptoAddressMapper;
import com.sportbet.crypto.mapper.CryptoRechargeMapper;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.crypto.mq.CryptoMqProducer;
import com.sportbet.crypto.properties.CryptoProperties;
import com.sportbet.crypto.service.impl.CryptoServiceImpl;
import com.sportbet.crypto.util.CryptoSignUtil;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.env.Environment;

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
class CryptoServiceTest {

    private static final String API_KEY = "sportbet-crypto-callback-secret";
    private static final String USER_ADDRESS = "TUserAddr123456789";
    private static final String TX_HASH = "0xabc123def456";

    @Mock
    private CryptoAddressMapper cryptoAddressMapper;
    @Mock
    private CryptoRechargeMapper cryptoRechargeMapper;
    @Mock
    private CryptoWithdrawMapper cryptoWithdrawMapper;
    @Mock
    private BlockchainTxMapper blockchainTxMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private WalletAccountService walletAccountService;
    @Mock
    private CryptoMqProducer cryptoMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private Environment environment;

    @InjectMocks
    private CryptoServiceImpl cryptoService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CryptoProperties cryptoProperties;
    private CryptoAddress userAddress;
    private BalanceVO sufficientBalance;

    @BeforeEach
    void setUp() {
        cryptoProperties = new CryptoProperties();
        cryptoProperties.setApiKey(API_KEY);
        cryptoProperties.setHotWalletBalance(new BigDecimal("1000000.0000"));

        cryptoService = new CryptoServiceImpl(
                cryptoAddressMapper, cryptoRechargeMapper, cryptoWithdrawMapper, blockchainTxMapper,
                ledgerService, walletAccountService, cryptoProperties, cryptoMqProducer,
                snowflakeIdGenerator, objectMapper, environment);

        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});

        userAddress = new CryptoAddress();
        userAddress.setId(100L);
        userAddress.setUserId(2001L);
        userAddress.setChainType("TRC20");
        userAddress.setAddress(USER_ADDRESS);
        userAddress.setStatus(1);
        userAddress.setCreatedAt(LocalDateTime.now());

        sufficientBalance = BalanceVO.builder()
                .userId(2001L)
                .availableBalance(new BigDecimal("10000.0000"))
                .frozenBalance(BigDecimal.ZERO)
                .totalBalance(new BigDecimal("10000.0000"))
                .build();
    }

    @Test
    void getAddress_createNew() {
        when(cryptoAddressMapper.selectByUserAndChain(2001L, "TRC20")).thenReturn(null);
        when(snowflakeIdGenerator.nextId()).thenReturn(90001L);
        doAnswer(inv -> {
            CryptoAddress addr = inv.getArgument(0);
            addr.setId(100L);
            return 1;
        }).when(cryptoAddressMapper).insert(any(CryptoAddress.class));

        var result = cryptoService.getAddress(2001L, "TRC20");

        assertNotNull(result.getAddress());
        assertEquals("TRC20", result.getChainType());
        assertEquals(20, result.getRequiredConfirmations());
        verify(cryptoAddressMapper).insert(any(CryptoAddress.class));
    }

    @Test
    void getAddress_existing() {
        when(cryptoAddressMapper.selectByUserAndChain(2001L, "TRC20")).thenReturn(userAddress);

        var result = cryptoService.getAddress(2001L, "TRC20");

        assertEquals(USER_ADDRESS, result.getAddress());
        verify(cryptoAddressMapper, never()).insert(any());
    }

    @Test
    void createWithdraw_success() {
        CryptoWithdrawDTO request = new CryptoWithdrawDTO();
        request.setChainType("TRC20");
        request.setToAddress("TTargetAddr987654321");
        request.setAmount(new BigDecimal("100.0000"));

        when(walletAccountService.queryBalance(any())).thenReturn(sufficientBalance);
        when(snowflakeIdGenerator.nextId()).thenReturn(80001L);
        doAnswer(inv -> {
            CryptoWithdraw w = inv.getArgument(0);
            w.setId(1L);
            return 1;
        }).when(cryptoWithdrawMapper).insert(any(CryptoWithdraw.class));
        when(ledgerService.freeze(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(5001L).ledgerNo("LG5001").build());

        var result = cryptoService.createWithdraw(2001L, request);

        assertNotNull(result.getWithdrawNo());
        assertEquals(CryptoWithdrawStatus.BROADCASTING.getCode(), result.getStatus());
        assertEquals(new BigDecimal("1.0000"), result.getFee());
        verify(ledgerService).freeze(any(LedgerCommand.class));
        verify(cryptoMqProducer).publishWithdraw(any());
    }

    @Test
    void createWithdraw_balanceNotEnough() {
        CryptoWithdrawDTO request = new CryptoWithdrawDTO();
        request.setChainType("TRC20");
        request.setToAddress("TTargetAddr987654321");
        request.setAmount(new BigDecimal("100.0000"));

        BalanceVO lowBalance = BalanceVO.builder()
                .availableBalance(new BigDecimal("50.0000"))
                .build();
        when(walletAccountService.queryBalance(any())).thenReturn(lowBalance);

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.createWithdraw(2001L, request));
        assertEquals(ResultCodeEnum.BALANCE_NOT_ENOUGH.getCode(), ex.getCode());
        verify(ledgerService, never()).freeze(any());
    }

    @Test
    void createWithdraw_hotWalletInsufficient() {
        CryptoWithdrawDTO request = new CryptoWithdrawDTO();
        request.setChainType("TRC20");
        request.setToAddress("TTargetAddr987654321");
        request.setAmount(new BigDecimal("500.0000"));

        BalanceVO richBalance = BalanceVO.builder()
                .userId(2001L)
                .availableBalance(new BigDecimal("10000.0000"))
                .build();
        when(walletAccountService.queryBalance(any())).thenReturn(richBalance);
        cryptoProperties.setHotWalletBalance(new BigDecimal("100.0000"));

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.createWithdraw(2001L, request));
        assertEquals(ResultCodeEnum.SYSTEM_BUSY.getCode(), ex.getCode());
        verify(ledgerService, never()).freeze(any());
    }

    @Test
    void handleRechargeCallback_success() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(null);
        doAnswer(inv -> {
            CryptoRecharge r = inv.getArgument(0);
            r.setId(1L);
            return 1;
        }).when(cryptoRechargeMapper).insert(any(CryptoRecharge.class));
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).ledgerNo("LG6001").build());

        var result = cryptoService.handleRechargeCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService).recharge(any(LedgerCommand.class));
        ArgumentCaptor<CryptoRecharge> captor = ArgumentCaptor.forClass(CryptoRecharge.class);
        verify(cryptoRechargeMapper).updateById(captor.capture());
        assertEquals(CryptoRechargeStatus.CREDITED.getCode(), captor.getValue().getStatus());
        assertEquals(6001L, captor.getValue().getLedgerId());
        verify(cryptoMqProducer, org.mockito.Mockito.times(2)).publishRecharge(any());
    }

    @Test
    void handleRechargeCallback_insufficientConfirmations() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(5, "SUCCESS");

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(null);
        doAnswer(inv -> {
            CryptoRecharge r = inv.getArgument(0);
            r.setId(1L);
            return 1;
        }).when(cryptoRechargeMapper).insert(any(CryptoRecharge.class));

        var result = cryptoService.handleRechargeCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void handleRechargeCallback_alreadyCredited() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");
        CryptoRecharge credited = buildPendingRecharge();
        credited.setStatus(CryptoRechargeStatus.CREDITED.getCode());
        credited.setLedgerId(6001L);

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(credited);

        var result = cryptoService.handleRechargeCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
        verify(cryptoRechargeMapper, never()).insert(any());
    }

    @Test
    void handleRechargeCallback_duplicateBroadcast() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");
        CryptoRecharge confirming = buildPendingRecharge();
        confirming.setStatus(CryptoRechargeStatus.CONFIRMING.getCode());
        confirming.setConfirmations(20);

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(confirming);
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6002L).ledgerNo("LG6002").build());

        cryptoService.handleRechargeCallback(callback);
        creditedRecharge(confirming);

        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(confirming);
        var second = cryptoService.handleRechargeCallback(callback);

        assertEquals("SUCCESS", second.getCode());
        verify(ledgerService).recharge(any());
    }

    private void creditedRecharge(CryptoRecharge recharge) {
        recharge.setStatus(CryptoRechargeStatus.CREDITED.getCode());
        recharge.setLedgerId(6002L);
    }

    @Test
    void handleRechargeCallback_signError() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");
        callback.setSign("invalid-sign");

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.handleRechargeCallback(callback));
        assertEquals(ResultCodeEnum.SIGN_VERIFY_FAILED.getCode(), ex.getCode());
    }

    @Test
    void handleRechargeCallback_addressNotFound() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");
        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.handleRechargeCallback(callback));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void handleRechargeCallback_chainMismatch() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");
        callback.setChain("ERC20");
        String content = CryptoSignUtil.buildSignContent(
                callback.getAddress(), callback.getTxHash(), callback.getChain(),
                callback.getAmount(), callback.getConfirmations(), callback.getStatus(), callback.getTimestamp());
        callback.setSign(CryptoSignUtil.sign(API_KEY, content));

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.handleRechargeCallback(callback));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void handleRechargeCallback_ledgerFailRollback() {
        CryptoRechargeCallbackDTO callback = buildRechargeCallback(20, "SUCCESS");

        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(null);
        doAnswer(inv -> {
            CryptoRecharge r = inv.getArgument(0);
            r.setId(1L);
            return 1;
        }).when(cryptoRechargeMapper).insert(any(CryptoRecharge.class));
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY))
                .when(ledgerService).recharge(any(LedgerCommand.class));

        assertThrows(BizException.class, () -> cryptoService.handleRechargeCallback(callback));
        verify(cryptoRechargeMapper, never()).updateById(any());
    }

    @Test
    void handleWithdrawCallback_success() {
        CryptoWithdraw withdraw = buildBroadcastingWithdraw();
        CryptoWithdrawCallbackDTO callback = buildWithdrawCallback(withdraw.getWithdrawNo(), 20, "SUCCESS");

        when(cryptoWithdrawMapper.selectByWithdrawNo(withdraw.getWithdrawNo())).thenReturn(withdraw);
        when(cryptoWithdrawMapper.selectByWithdrawNoForUpdate(withdraw.getWithdrawNo())).thenReturn(withdraw);
        when(ledgerService.settle(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(7001L).ledgerNo("LG7001").build());

        var result = cryptoService.handleWithdrawCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService).settle(any(LedgerCommand.class));
        ArgumentCaptor<CryptoWithdraw> captor = ArgumentCaptor.forClass(CryptoWithdraw.class);
        verify(cryptoWithdrawMapper).updateById(captor.capture());
        assertEquals(CryptoWithdrawStatus.SUCCESS.getCode(), captor.getValue().getStatus());
        assertEquals(TX_HASH, captor.getValue().getTxHash());
    }

    @Test
    void handleWithdrawCallback_insufficientConfirmations() {
        CryptoWithdraw withdraw = buildBroadcastingWithdraw();
        CryptoWithdrawCallbackDTO callback = buildWithdrawCallback(withdraw.getWithdrawNo(), 3, "SUCCESS");

        when(cryptoWithdrawMapper.selectByWithdrawNo(withdraw.getWithdrawNo())).thenReturn(withdraw);
        when(cryptoWithdrawMapper.selectByWithdrawNoForUpdate(withdraw.getWithdrawNo())).thenReturn(withdraw);

        var result = cryptoService.handleWithdrawCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).settle(any());
        verify(ledgerService, never()).unfreeze(any());
        verify(cryptoMqProducer).publishConfirmation(any());
    }

    @Test
    void handleWithdrawCallback_failUnfreeze() {
        CryptoWithdraw withdraw = buildBroadcastingWithdraw();
        CryptoWithdrawCallbackDTO callback = buildWithdrawCallback(withdraw.getWithdrawNo(), 20, "FAIL");

        when(cryptoWithdrawMapper.selectByWithdrawNo(withdraw.getWithdrawNo())).thenReturn(withdraw);
        when(cryptoWithdrawMapper.selectByWithdrawNoForUpdate(withdraw.getWithdrawNo())).thenReturn(withdraw);
        when(ledgerService.unfreeze(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(7002L).ledgerNo("LG7002").build());

        var result = cryptoService.handleWithdrawCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService).unfreeze(any(LedgerCommand.class));
        verify(ledgerService, never()).settle(any());
        ArgumentCaptor<CryptoWithdraw> captor = ArgumentCaptor.forClass(CryptoWithdraw.class);
        verify(cryptoWithdrawMapper).updateById(captor.capture());
        assertEquals(CryptoWithdrawStatus.FAILED.getCode(), captor.getValue().getStatus());
    }

    @Test
    void handleWithdrawCallback_duplicateBroadcast() {
        CryptoWithdraw withdraw = buildBroadcastingWithdraw();
        withdraw.setStatus(CryptoWithdrawStatus.SUCCESS.getCode());
        withdraw.setTxHash(TX_HASH);
        CryptoWithdrawCallbackDTO callback = buildWithdrawCallback(withdraw.getWithdrawNo(), 20, "SUCCESS");

        when(cryptoWithdrawMapper.selectByWithdrawNo(withdraw.getWithdrawNo())).thenReturn(withdraw);

        var result = cryptoService.handleWithdrawCallback(callback);

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).settle(any());
        verify(cryptoWithdrawMapper, never()).updateById(any());
    }

    @Test
    void handleWithdrawCallback_orderNotFound() {
        CryptoWithdrawCallbackDTO callback = buildWithdrawCallback("UW_NOT_EXIST", 20, "SUCCESS");
        when(cryptoWithdrawMapper.selectByWithdrawNo("UW_NOT_EXIST")).thenReturn(null);
        when(cryptoWithdrawMapper.selectByTxHash(TX_HASH)).thenReturn(null);
        when(cryptoWithdrawMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> cryptoService.handleWithdrawCallback(callback));
        assertEquals(ResultCodeEnum.ORDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void mockRecharge_success() {
        CryptoMockRechargeDTO request = new CryptoMockRechargeDTO();
        request.setChainType("TRC20");
        request.setAmount(new BigDecimal("100.0000"));
        request.setTxHash("MOCK_TX_100");

        when(cryptoAddressMapper.selectByUserAndChain(2001L, "TRC20")).thenReturn(userAddress);
        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        when(cryptoRechargeMapper.selectByTxHashForUpdate("MOCK_TX_100")).thenReturn(null);
        doAnswer(inv -> {
            CryptoRecharge r = inv.getArgument(0);
            r.setId(1L);
            return 1;
        }).when(cryptoRechargeMapper).insert(any(CryptoRecharge.class));
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(
                LedgerResult.builder().success(true).ledgerId(6001L).ledgerNo("LG6001").build());
        when(cryptoRechargeMapper.selectByTxHash("MOCK_TX_100")).thenAnswer(inv -> {
            CryptoRecharge credited = buildPendingRecharge();
            credited.setTxHash("MOCK_TX_100");
            credited.setStatus(CryptoRechargeStatus.CREDITED.getCode());
            credited.setLedgerId(6001L);
            return credited;
        });

        var result = cryptoService.mockRecharge(2001L, request);

        assertEquals("MOCK_TX_100", result.getTxHash());
        assertEquals(CryptoRechargeStatus.CREDITED.getCode(), result.getStatus());
        verify(ledgerService).recharge(any(LedgerCommand.class));
    }

    @Test
    void mockRecharge_idempotentTxHash() {
        CryptoMockRechargeDTO request = new CryptoMockRechargeDTO();
        request.setChainType("TRC20");
        request.setAmount(new BigDecimal("100.0000"));
        request.setTxHash(TX_HASH);

        when(cryptoAddressMapper.selectByUserAndChain(2001L, "TRC20")).thenReturn(userAddress);
        when(cryptoAddressMapper.selectByAddress(USER_ADDRESS)).thenReturn(userAddress);
        CryptoRecharge credited = buildPendingRecharge();
        credited.setStatus(CryptoRechargeStatus.CREDITED.getCode());
        credited.setLedgerId(6001L);
        when(cryptoRechargeMapper.selectByTxHashForUpdate(TX_HASH)).thenReturn(credited);
        when(cryptoRechargeMapper.selectByTxHash(TX_HASH)).thenReturn(credited);

        var result = cryptoService.mockRecharge(2001L, request);

        assertEquals(TX_HASH, result.getTxHash());
        verify(ledgerService, never()).recharge(any(LedgerCommand.class));
    }

    @Test
    void rechargeHistory_success() {
        CryptoRecharge recharge = buildPendingRecharge();
        Page<CryptoRecharge> page = new Page<>(1, 10);
        page.setRecords(List.of(recharge));
        page.setTotal(1);

        when(cryptoRechargeMapper.selectPage(any(), any())).thenReturn(page);

        CryptoHistoryQueryDTO query = new CryptoHistoryQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);

        var result = cryptoService.rechargeHistory(2001L, query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertEquals(TX_HASH, result.getRecords().get(0).getTxHash());
    }

    @Test
    void withdrawHistory_success() {
        CryptoWithdraw withdraw = buildBroadcastingWithdraw();
        Page<CryptoWithdraw> page = new Page<>(1, 10);
        page.setRecords(List.of(withdraw));
        page.setTotal(1);

        when(cryptoWithdrawMapper.selectPage(any(), any())).thenReturn(page);

        CryptoHistoryQueryDTO query = new CryptoHistoryQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);

        var result = cryptoService.withdrawHistory(2001L, query);

        assertEquals(1, result.getTotal());
        assertEquals(withdraw.getWithdrawNo(), result.getRecords().get(0).getWithdrawNo());
    }

    private CryptoRecharge buildPendingRecharge() {
        CryptoRecharge recharge = new CryptoRecharge();
        recharge.setId(1L);
        recharge.setRechargeNo("UR80001");
        recharge.setUserId(2001L);
        recharge.setAddressId(100L);
        recharge.setChainType("TRC20");
        recharge.setTxHash(TX_HASH);
        recharge.setToAddress(USER_ADDRESS);
        recharge.setAmount(new BigDecimal("100.0000"));
        recharge.setConfirmations(5);
        recharge.setRequiredConfirmations(20);
        recharge.setStatus(CryptoRechargeStatus.PENDING.getCode());
        recharge.setCreatedAt(LocalDateTime.now());
        return recharge;
    }

    private CryptoWithdraw buildBroadcastingWithdraw() {
        CryptoWithdraw withdraw = new CryptoWithdraw();
        withdraw.setId(2L);
        withdraw.setWithdrawNo("UW80001");
        withdraw.setUserId(2001L);
        withdraw.setChainType("TRC20");
        withdraw.setToAddress("TTargetAddr987654321");
        withdraw.setAmount(new BigDecimal("100.0000"));
        withdraw.setFee(new BigDecimal("1.0000"));
        withdraw.setActualAmount(new BigDecimal("100.0000"));
        withdraw.setStatus(CryptoWithdrawStatus.BROADCASTING.getCode());
        withdraw.setFreezeLedgerId(5001L);
        withdraw.setCreatedAt(LocalDateTime.now());
        return withdraw;
    }

    private CryptoRechargeCallbackDTO buildRechargeCallback(int confirmations, String status) {
        CryptoRechargeCallbackDTO dto = new CryptoRechargeCallbackDTO();
        dto.setAddress(USER_ADDRESS);
        dto.setTxHash(TX_HASH);
        dto.setChain("TRC20");
        dto.setAmount(new BigDecimal("100.0000"));
        dto.setConfirmations(confirmations);
        dto.setStatus(status);
        dto.setTimestamp("1718000000");
        String content = CryptoSignUtil.buildSignContent(
                dto.getAddress(), dto.getTxHash(), dto.getChain(),
                dto.getAmount(), dto.getConfirmations(), dto.getStatus(), dto.getTimestamp());
        dto.setSign(CryptoSignUtil.sign(API_KEY, content));
        return dto;
    }

    private CryptoWithdrawCallbackDTO buildWithdrawCallback(String withdrawNo, int confirmations, String status) {
        CryptoWithdrawCallbackDTO dto = new CryptoWithdrawCallbackDTO();
        dto.setWithdrawNo(withdrawNo);
        dto.setAddress("THotWalletAddr000001");
        dto.setTxHash(TX_HASH);
        dto.setChain("TRC20");
        dto.setAmount(new BigDecimal("100.0000"));
        dto.setConfirmations(confirmations);
        dto.setStatus(status);
        dto.setTimestamp("1718000001");
        String content = CryptoSignUtil.buildSignContent(
                dto.getAddress(), dto.getTxHash(), dto.getChain(),
                dto.getAmount(), dto.getConfirmations(), dto.getStatus(), dto.getTimestamp());
        dto.setSign(CryptoSignUtil.sign(API_KEY, content));
        return dto;
    }
}
