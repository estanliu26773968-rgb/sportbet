package com.sportbet.wallet.service;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.entity.WalletFreezeRecord;
import com.sportbet.wallet.domain.entity.WalletLedger;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.FreezeStatus;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.LedgerDirection;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.mapper.WalletFreezeRecordMapper;
import com.sportbet.wallet.mapper.WalletLedgerMapper;
import com.sportbet.wallet.service.impl.LedgerServiceImpl;
import com.sportbet.wallet.util.AmountUtil;
import com.sportbet.wallet.util.RedisLockUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LedgerServiceTest {

    @Mock
    private WalletAccountService walletAccountService;
    @Mock
    private WalletAccountMapper walletAccountMapper;
    @Mock
    private WalletLedgerMapper walletLedgerMapper;
    @Mock
    private WalletFreezeRecordMapper walletFreezeRecordMapper;
    @Mock
    private LedgerIdempotentService idempotentService;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Mock
    private RedisLockUtil redisLockUtil;

    @InjectMocks
    private LedgerServiceImpl ledgerService;

    private WalletAccount account;

    @BeforeEach
    void setUp() {
        account = new WalletAccount();
        account.setId(1001L);
        account.setUserId(2001L);
        account.setAccountType(AccountType.FIAT.getCode());
        account.setCurrency("CNY");
        account.setAvailableBalance(new BigDecimal("1000.0000"));
        account.setFrozenBalance(AmountUtil.zero());
        account.setVersion(1);
        account.setStatus(1);
        account.setCreatedAt(LocalDateTime.now());
        account.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void recharge_success() {
        LedgerCommand command = baseCommand("RECHARGE-001", LedgerBizType.RECHARGE, "RO001", "100.0000");
        mockHappyPath();

        LedgerResult result = ledgerService.recharge(command);

        assertTrue(result.isSuccess());
        assertFalse(result.isDuplicate());
        assertEquals(new BigDecimal("1100.0000"), result.getAvailableBalance());
        assertEquals(AmountUtil.zero(), result.getFrozenBalance());

        ArgumentCaptor<WalletLedger> ledgerCaptor = ArgumentCaptor.forClass(WalletLedger.class);
        verify(walletLedgerMapper).insert(ledgerCaptor.capture());
        assertEquals(LedgerDirection.IN.getCode(), ledgerCaptor.getValue().getDirection());
        verify(walletAccountMapper).updateById(any(WalletAccount.class));
        verify(idempotentService).cache(eq("RECHARGE-001"), any(LedgerResult.class));
    }

    @Test
    void withdraw_fromFrozen_success() {
        LedgerCommand freezeCmd = baseCommand("FREEZE-001", LedgerBizType.WITHDRAW, "WO001", "100.0000");
        mockHappyPath();
        when(walletFreezeRecordMapper.selectActiveByBizOrder(anyString(), anyString())).thenReturn(null, activeFreeze());

        ledgerService.freeze(freezeCmd);
        assertEquals(new BigDecimal("900.0000"), account.getAvailableBalance());
        assertEquals(new BigDecimal("100.0000"), account.getFrozenBalance());

        LedgerCommand withdrawCmd = baseCommand("WITHDRAW-001", LedgerBizType.WITHDRAW, "WO001", "100.0000");
        when(idempotentService.getCached("WITHDRAW-001")).thenReturn(null);
        when(idempotentService.markProcessing("WITHDRAW-001")).thenReturn(true);
        when(walletLedgerMapper.selectByIdempotent(eq(LedgerBizType.WITHDRAW.getCode()), eq("WO001"), eq(LedgerDirection.OUT.getCode())))
                .thenReturn(null);

        LedgerResult result = ledgerService.withdraw(withdrawCmd);

        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("900.0000"), result.getAvailableBalance());
        assertEquals(AmountUtil.zero(), result.getFrozenBalance());
    }

    @Test
    void duplicateRequest_returnsCachedResult() {
        LedgerCommand command = baseCommand("DUP-001", LedgerBizType.RECHARGE, "RO-DUP", "50.0000");
        LedgerResult cached = LedgerResult.builder()
                .success(true).duplicate(true).ledgerNo("LG-CACHED").amount(new BigDecimal("50.0000")).build();
        when(idempotentService.getCached("DUP-001")).thenReturn(cached);

        LedgerResult result = ledgerService.recharge(command);

        assertTrue(result.isDuplicate());
        assertEquals("LG-CACHED", result.getLedgerNo());
        verify(walletLedgerMapper, never()).insert(any());
    }

    @Test
    void duplicateCallback_returnsExistingLedger() {
        LedgerCommand command = baseCommand("DUP-DB-001", LedgerBizType.RECHARGE, "RO-DB", "80.0000");
        when(idempotentService.getCached("DUP-DB-001")).thenReturn(null);
        when(idempotentService.markProcessing("DUP-DB-001")).thenReturn(true);
        when(walletAccountService.getOrCreateAccount(anyLong(), any(), anyString(), any())).thenReturn(account);
        when(redisLockUtil.tryLockWithRetry(anyString(), anyLong(), anyInt())).thenReturn("token");
        WalletLedger existing = buildLedger("LG-EXIST", LedgerDirection.IN, new BigDecimal("80.0000"));
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), anyString())).thenReturn(existing);
        when(walletAccountService.getById(1001L)).thenReturn(account);

        LedgerResult result = ledgerService.recharge(command);

        assertTrue(result.isDuplicate());
        assertEquals("LG-EXIST", result.getLedgerNo());
        verify(walletLedgerMapper, never()).insert(any());
    }

    @Test
    void concurrentFreeze_secondFailsWhenBalanceInsufficient() {
        LedgerCommand command = baseCommand("FREEZE-002", LedgerBizType.SPORT_BET, "BET-002", "100.0000");
        mockHappyPath();
        when(walletFreezeRecordMapper.selectActiveByBizOrder(anyString(), anyString())).thenReturn(null);

        LedgerResult first = ledgerService.freeze(command);
        assertTrue(first.isSuccess());
        assertEquals(new BigDecimal("900.0000"), first.getAvailableBalance());
        assertEquals(new BigDecimal("100.0000"), first.getFrozenBalance());

        account.setAvailableBalance(new BigDecimal("900.0000"));
        account.setFrozenBalance(new BigDecimal("100.0000"));
        when(idempotentService.getCached("FREEZE-003")).thenReturn(null);
        when(idempotentService.markProcessing("FREEZE-003")).thenReturn(true);
        when(walletAccountService.getOrCreateAccount(anyLong(), any(), anyString(), any())).thenReturn(account);
        when(redisLockUtil.tryLockWithRetry(anyString(), anyLong(), anyInt())).thenReturn("token2");
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), anyString())).thenReturn(null);
        when(walletAccountService.getAccountForUpdate(1001L)).thenReturn(account);

        LedgerCommand second = baseCommand("FREEZE-003", LedgerBizType.SPORT_BET, "BET-003", "950.0000");
        BizException ex = assertThrows(BizException.class, () -> ledgerService.freeze(second));
        assertEquals(ResultCodeEnum.BALANCE_NOT_ENOUGH.getCode(), ex.getCode());
    }

    @Test
    void concurrentUnfreeze_success() {
        account.setAvailableBalance(new BigDecimal("900.0000"));
        account.setFrozenBalance(new BigDecimal("100.0000"));
        LedgerCommand command = baseCommand("UNFREEZE-001", LedgerBizType.SPORT_BET, "BET-U1", "100.0000");
        mockHappyPath();
        when(walletFreezeRecordMapper.selectActiveByBizOrder(anyString(), eq("BET-U1"))).thenReturn(activeFreeze());

        LedgerResult result = ledgerService.unfreeze(command);

        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("1000.0000"), result.getAvailableBalance());
        assertEquals(AmountUtil.zero(), result.getFrozenBalance());
    }

    @Test
    void transactionRollback_whenAccountUpdateFails() {
        LedgerCommand command = baseCommand("ROLLBACK-001", LedgerBizType.RECHARGE, "RO-RB", "10.0000");
        mockHappyPath();
        when(walletAccountMapper.updateById(any(WalletAccount.class))).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> ledgerService.recharge(command));
        assertEquals(ResultCodeEnum.SYSTEM_BUSY.getCode(), ex.getCode());
        verify(walletLedgerMapper, times(1)).insert(any(WalletLedger.class));
    }

    @Test
    void settleWin_unfreezeAndCredit() {
        LedgerCommand freezeCmd = baseCommand("FREEZE-SW1", LedgerBizType.SPORT_BET, "BET-SW1", "100.0000");
        mockHappyPath();
        when(walletFreezeRecordMapper.selectActiveByBizOrder(anyString(), anyString())).thenReturn(null, activeFreeze("BET-SW1"));
        ledgerService.freeze(freezeCmd);

        LedgerCommand command = baseCommand("SETTLE-WIN-001", LedgerBizType.SPORT_SETTLE, "BET-SW1", "100.0000");
        command.setSettleType(SettleType.WIN);
        command.setWinAmount(new BigDecimal("250.0000"));

        when(idempotentService.getCached(anyString())).thenReturn(null);
        when(idempotentService.markProcessing(anyString())).thenReturn(true);
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), anyString())).thenReturn(null);
        when(walletFreezeRecordMapper.selectActiveByBizOrder(eq(LedgerBizType.SPORT_BET.getCode()), eq("BET-SW1")))
                .thenReturn(activeFreeze("BET-SW1"));

        LedgerResult result = ledgerService.settle(command);

        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("1150.0000"), result.getAvailableBalance());
        verify(walletLedgerMapper, times(3)).insert(any(WalletLedger.class));
    }

    @Test
    void settleWin_partialGrossPayoutCreditsAndDebitsNetLoss() {
        LedgerCommand freezeCmd = baseCommand("FREEZE-PW1", LedgerBizType.CASINO_BET, "DT-PW1", "60.0000");
        mockHappyPath();
        when(walletFreezeRecordMapper.selectActiveByBizOrder(anyString(), anyString())).thenReturn(null, activeFreeze("DT-PW1"));
        ledgerService.freeze(freezeCmd);

        LedgerCommand command = baseCommand("SETTLE-PW1", LedgerBizType.CASINO_SETTLE, "DT-PW1", "60.0000");
        command.setSettleType(SettleType.WIN);
        command.setWinAmount(new BigDecimal("20.0000"));

        when(idempotentService.getCached(anyString())).thenReturn(null);
        when(idempotentService.markProcessing(anyString())).thenReturn(true);
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), anyString())).thenReturn(null);
        when(walletFreezeRecordMapper.selectActiveByBizOrder(eq(LedgerBizType.CASINO_BET.getCode()), eq("DT-PW1")))
                .thenReturn(activeFreeze("DT-PW1"));

        LedgerResult result = ledgerService.settle(command);

        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("960.0000"), result.getAvailableBalance());
        verify(walletLedgerMapper, times(3)).insert(any(WalletLedger.class));
    }

    @Test
    void insertDuplicateKey_fallbackToExisting() {
        LedgerCommand command = baseCommand("DUP-KEY-001", LedgerBizType.RECHARGE, "RO-DK", "30.0000");
        when(idempotentService.getCached("DUP-KEY-001")).thenReturn(null);
        when(idempotentService.markProcessing("DUP-KEY-001")).thenReturn(true);
        when(walletAccountService.getOrCreateAccount(anyLong(), any(), anyString(), any())).thenReturn(account);
        when(redisLockUtil.tryLockWithRetry(anyString(), anyLong(), anyInt())).thenReturn("token");
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), eq(LedgerDirection.IN.getCode())))
                .thenReturn(null)
                .thenReturn(buildLedger("LG-DUPKEY", LedgerDirection.IN, new BigDecimal("30.0000")));
        when(walletAccountService.getAccountForUpdate(1001L)).thenReturn(account);
        when(snowflakeIdGenerator.nextId()).thenReturn(99L);
        doThrow(new DuplicateKeyException("dup")).when(walletLedgerMapper).insert(any(WalletLedger.class));
        when(walletAccountService.getById(1001L)).thenReturn(account);

        LedgerResult result = ledgerService.recharge(command);

        assertTrue(result.isDuplicate());
        assertEquals("LG-DUPKEY", result.getLedgerNo());
    }

    private void mockHappyPath() {
        when(idempotentService.getCached(anyString())).thenReturn(null);
        when(idempotentService.markProcessing(anyString())).thenReturn(true);
        when(walletAccountService.getOrCreateAccount(anyLong(), any(), anyString(), any())).thenReturn(account);
        when(walletAccountService.getById(1001L)).thenReturn(account);
        when(redisLockUtil.tryLockWithRetry(anyString(), anyLong(), anyInt())).thenReturn("lock-token");
        when(walletLedgerMapper.selectByIdempotent(anyString(), anyString(), anyString())).thenReturn(null);
        when(walletAccountService.getAccountForUpdate(1001L)).thenAnswer(inv -> cloneAccount(account));
        when(walletAccountMapper.updateById(any(WalletAccount.class))).thenAnswer(inv -> {
            WalletAccount updated = inv.getArgument(0);
            account.setAvailableBalance(updated.getAvailableBalance());
            account.setFrozenBalance(updated.getFrozenBalance());
            account.setVersion(updated.getVersion());
            return 1;
        });
        when(snowflakeIdGenerator.nextId()).thenReturn(1L, 2L, 3L, 4L, 5L);
        doAnswer(inv -> {
            WalletLedger ledger = inv.getArgument(0);
            ledger.setId(System.nanoTime());
            return 1;
        }).when(walletLedgerMapper).insert(any(WalletLedger.class));
    }

    private WalletAccount cloneAccount(WalletAccount source) {
        WalletAccount copy = new WalletAccount();
        copy.setId(source.getId());
        copy.setUserId(source.getUserId());
        copy.setAccountType(source.getAccountType());
        copy.setCurrency(source.getCurrency());
        copy.setAvailableBalance(source.getAvailableBalance());
        copy.setFrozenBalance(source.getFrozenBalance());
        copy.setVersion(source.getVersion());
        copy.setStatus(source.getStatus());
        return copy;
    }

    private WalletFreezeRecord activeFreeze() {
        return activeFreeze("BET-U1");
    }

    private WalletFreezeRecord activeFreeze(String bizOrderNo) {
        WalletFreezeRecord record = new WalletFreezeRecord();
        record.setId(10L);
        record.setBizType(LedgerBizType.SPORT_BET.getCode());
        record.setBizOrderNo(bizOrderNo);
        record.setAmount(new BigDecimal("100.0000"));
        record.setStatus(FreezeStatus.FROZEN.getCode());
        return record;
    }

    private WalletLedger buildLedger(String ledgerNo, LedgerDirection direction, BigDecimal amount) {
        WalletLedger ledger = new WalletLedger();
        ledger.setId(500L);
        ledger.setLedgerNo(ledgerNo);
        ledger.setAccountId(1001L);
        ledger.setUserId(2001L);
        ledger.setBizType(LedgerBizType.RECHARGE.getCode());
        ledger.setBizOrderNo("RO-DB");
        ledger.setDirection(direction.getCode());
        ledger.setAmount(amount);
        return ledger;
    }

    private LedgerCommand baseCommand(String idempotentKey, LedgerBizType bizType, String bizOrderNo, String amount) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(2001L);
        command.setAccountType(AccountType.FIAT);
        command.setCurrency("CNY");
        command.setBizType(bizType);
        command.setBizOrderNo(bizOrderNo);
        command.setAmount(new BigDecimal(amount));
        return command;
    }
}
