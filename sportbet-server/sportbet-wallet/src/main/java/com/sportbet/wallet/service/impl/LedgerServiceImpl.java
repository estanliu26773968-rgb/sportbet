package com.sportbet.wallet.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.entity.WalletAccount;
import com.sportbet.wallet.domain.entity.WalletFreezeRecord;
import com.sportbet.wallet.domain.entity.WalletLedger;
import com.sportbet.wallet.domain.enums.FreezeStatus;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.LedgerDirection;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.mapper.WalletAccountMapper;
import com.sportbet.wallet.mapper.WalletFreezeRecordMapper;
import com.sportbet.wallet.mapper.WalletLedgerMapper;
import com.sportbet.wallet.service.LedgerIdempotentService;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.util.AmountUtil;
import com.sportbet.wallet.util.RedisLockUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class LedgerServiceImpl implements LedgerService {

    private final WalletAccountService walletAccountService;
    private final WalletAccountMapper walletAccountMapper;
    private final WalletLedgerMapper walletLedgerMapper;
    private final WalletFreezeRecordMapper walletFreezeRecordMapper;
    private final LedgerIdempotentService idempotentService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final RedisLockUtil redisLockUtil;

    public LedgerServiceImpl(WalletAccountService walletAccountService,
                             WalletAccountMapper walletAccountMapper,
                             WalletLedgerMapper walletLedgerMapper,
                             WalletFreezeRecordMapper walletFreezeRecordMapper,
                             LedgerIdempotentService idempotentService,
                             SnowflakeIdGenerator snowflakeIdGenerator,
                             RedisLockUtil redisLockUtil) {
        this.walletAccountService = walletAccountService;
        this.walletAccountMapper = walletAccountMapper;
        this.walletLedgerMapper = walletLedgerMapper;
        this.walletFreezeRecordMapper = walletFreezeRecordMapper;
        this.idempotentService = idempotentService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.redisLockUtil = redisLockUtil;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult recharge(LedgerCommand command) {
        return execute(command, LedgerDirection.IN, OperationType.CREDIT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult withdraw(LedgerCommand command) {
        if (isDirectDebit(command.getBizType())) {
            return execute(command, LedgerDirection.OUT, OperationType.DIRECT_DEBIT);
        }
        return execute(command, LedgerDirection.OUT, OperationType.WITHDRAW_DEBIT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult freeze(LedgerCommand command) {
        return execute(command, LedgerDirection.FREEZE, OperationType.FREEZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult unfreeze(LedgerCommand command) {
        return execute(command, LedgerDirection.UNFREEZE, OperationType.UNFREEZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult settle(LedgerCommand command) {
        if (command.getSettleType() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "settleType不能为空");
        }
        return switch (command.getSettleType()) {
            case WIN -> settleWin(command);
            case LOSE -> settleLose(command);
            case PUSH -> unfreeze(command);
        };
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LedgerResult refund(LedgerCommand command) {
        return unfreeze(command);
    }

    private LedgerResult settleWin(LedgerCommand command) {
        BigDecimal stake = AmountUtil.normalize(command.getAmount());
        BigDecimal grossPayout = command.getWinAmount();

        LedgerResult unfreezeResult = execute(command, LedgerDirection.UNFREEZE, OperationType.UNFREEZE);
        if (!unfreezeResult.isSuccess()) {
            return unfreezeResult;
        }

        if (grossPayout == null || grossPayout.compareTo(BigDecimal.ZERO) <= 0) {
            return unfreezeResult;
        }

        if (grossPayout.compareTo(stake) < 0) {
            BigDecimal netLoss = AmountUtil.normalize(stake.subtract(grossPayout));
            LedgerCommand lossCommand = copyCommand(command);
            lossCommand.setIdempotentKey(command.getIdempotentKey() + ":SETTLE:LOSS");
            lossCommand.setBizOrderNo(command.getBizOrderNo() + ":SETTLE:LOSS");
            lossCommand.setAmount(netLoss);
            lossCommand.setBizType(resolveSettleBizType(command.getBizType()));
            return execute(lossCommand, LedgerDirection.OUT, OperationType.DIRECT_DEBIT);
        }

        BigDecimal netProfit = AmountUtil.normalize(grossPayout.subtract(stake));
        LedgerCommand creditCommand = copyCommand(command);
        creditCommand.setIdempotentKey(command.getIdempotentKey() + ":SETTLE:IN");
        creditCommand.setBizOrderNo(command.getBizOrderNo() + ":SETTLE");
        creditCommand.setAmount(netProfit);
        creditCommand.setBizType(resolveSettleBizType(command.getBizType()));

        return execute(creditCommand, LedgerDirection.IN, OperationType.CREDIT);
    }

    private LedgerResult settleLose(LedgerCommand command) {
        return execute(command, LedgerDirection.OUT, OperationType.SETTLE_LOSE);
    }

    private LedgerResult execute(LedgerCommand command, LedgerDirection direction, OperationType operationType) {
        validateCommand(command);
        String idempotentKey = command.getIdempotentKey();

        LedgerResult cached = idempotentService.getCached(idempotentKey);
        if (cached != null) {
            return cached;
        }

        if (operationType == OperationType.UNFREEZE || operationType == OperationType.SETTLE_LOSE) {
            requireActiveFreezeRecord(command);
        }

        if (!idempotentService.markProcessing(idempotentKey)) {
            cached = idempotentService.getCached(idempotentKey);
            if (cached != null) {
                return cached;
            }
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "请求处理中，请勿重复提交");
        }

        String lockToken = null;
        Long accountId = null;
        try {
            WalletAccount account = resolveAccount(command);
            accountId = account.getId();
            lockToken = redisLockUtil.tryLockWithRetry("account:" + accountId, 30, 2);
            if (lockToken == null) {
                if (operationType == OperationType.FREEZE) {
                    throw new BizException(ResultCodeEnum.BALANCE_CHECK_PENDING, "余额校验中，请稍后重试");
                }
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "账户繁忙，请稍后重试");
            }

            WalletLedger existing = walletLedgerMapper.selectByIdempotent(
                    command.getBizType().getCode(), command.getBizOrderNo(), direction.getCode());
            if (existing != null) {
                LedgerResult duplicate = buildResultFromLedger(existing, true);
                idempotentService.cache(idempotentKey, duplicate);
                return duplicate;
            }

            account = walletAccountService.getAccountForUpdate(account.getId());
            BigDecimal amount = AmountUtil.normalize(command.getAmount());

            LedgerContext ctx = new LedgerContext(account, amount, direction, operationType);
            applyBalanceChange(ctx);

            WalletLedger ledger = buildLedger(command, account, ctx, direction);
            try {
                walletLedgerMapper.insert(ledger);
            } catch (DuplicateKeyException ex) {
                WalletLedger dup = walletLedgerMapper.selectByIdempotent(
                        command.getBizType().getCode(), command.getBizOrderNo(), direction.getCode());
                LedgerResult duplicate = buildResultFromLedger(dup, true);
                idempotentService.cache(idempotentKey, duplicate);
                return duplicate;
            }

            account.setAvailableBalance(ctx.afterAvailable);
            account.setFrozenBalance(ctx.afterFrozen);
            account.setUpdatedAt(LocalDateTime.now());
            int updated = walletAccountMapper.updateById(account);
            if (updated == 0) {
                if (operationType == OperationType.FREEZE) {
                    throw new BizException(ResultCodeEnum.BALANCE_CHECK_PENDING, "余额更新冲突，请重试");
                }
                throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "余额更新失败，请重试");
            }

            handleFreezeRecord(command, ledger, operationType, ctx);

            LedgerResult result = LedgerResult.builder()
                    .success(true)
                    .duplicate(false)
                    .ledgerNo(ledger.getLedgerNo())
                    .ledgerId(ledger.getId())
                    .accountId(account.getId())
                    .userId(account.getUserId())
                    .bizType(command.getBizType())
                    .bizOrderNo(command.getBizOrderNo())
                    .direction(direction)
                    .amount(amount)
                    .availableBalance(ctx.afterAvailable)
                    .frozenBalance(ctx.afterFrozen)
                    .idempotentKey(idempotentKey)
                    .message("success")
                    .build();
            idempotentService.cache(idempotentKey, result);
            return result;
        } finally {
            if (lockToken != null && accountId != null) {
                redisLockUtil.unlock("account:" + accountId, lockToken);
            }
            idempotentService.clearProcessing(idempotentKey);
        }
    }

    private WalletAccount resolveAccount(LedgerCommand command) {
        if (command.getAccountId() != null) {
            return walletAccountService.getById(command.getAccountId());
        }
        return walletAccountService.getOrCreateAccount(
                command.getUserId(), command.getAccountType(), command.getCurrency(), command.getChainType());
    }

    private void applyBalanceChange(LedgerContext ctx) {
        WalletAccount account = ctx.account;
        BigDecimal amount = ctx.amount;
        ctx.beforeAvailable = account.getAvailableBalance();
        ctx.beforeFrozen = account.getFrozenBalance();

        switch (ctx.operationType) {
            case CREDIT -> {
                ctx.afterAvailable = AmountUtil.add(ctx.beforeAvailable, amount);
                ctx.afterFrozen = ctx.beforeFrozen;
            }
            case DIRECT_DEBIT -> {
                if (ctx.beforeAvailable.compareTo(amount) < 0) {
                    throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH);
                }
                ctx.afterAvailable = AmountUtil.subtract(ctx.beforeAvailable, amount);
                ctx.afterFrozen = ctx.beforeFrozen;
            }
            case WITHDRAW_DEBIT, SETTLE_LOSE -> {
                if (ctx.beforeFrozen.compareTo(amount) < 0) {
                    throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH, "冻结余额不足");
                }
                ctx.afterAvailable = ctx.beforeAvailable;
                ctx.afterFrozen = AmountUtil.subtract(ctx.beforeFrozen, amount);
            }
            case FREEZE -> {
                if (ctx.beforeAvailable.compareTo(amount) < 0) {
                    throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH);
                }
                ctx.afterAvailable = AmountUtil.subtract(ctx.beforeAvailable, amount);
                ctx.afterFrozen = AmountUtil.add(ctx.beforeFrozen, amount);
            }
            case UNFREEZE -> {
                if (ctx.beforeFrozen.compareTo(amount) < 0) {
                    throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH, "冻结余额不足");
                }
                ctx.afterAvailable = AmountUtil.add(ctx.beforeAvailable, amount);
                ctx.afterFrozen = AmountUtil.subtract(ctx.beforeFrozen, amount);
            }
            default -> throw new BizException(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    private void handleFreezeRecord(LedgerCommand command, WalletLedger ledger,
                                    OperationType operationType, LedgerContext ctx) {
        switch (operationType) {
            case FREEZE -> createFreezeRecord(command, ledger, ctx.amount);
            case UNFREEZE -> completeUnfreeze(command, ledger);
            case WITHDRAW_DEBIT, SETTLE_LOSE -> markFreezeDebited(command, ledger);
            default -> {
            }
        }
    }

    private void createFreezeRecord(LedgerCommand command, WalletLedger ledger, BigDecimal amount) {
        WalletFreezeRecord existing = walletFreezeRecordMapper.selectActiveByBizOrder(
                command.getBizType().getCode(), command.getBizOrderNo());
        if (existing != null) {
            return;
        }
        WalletFreezeRecord record = new WalletFreezeRecord();
        record.setFreezeNo("FZ" + snowflakeIdGenerator.nextId());
        record.setAccountId(ledger.getAccountId());
        record.setUserId(ledger.getUserId());
        record.setBizType(command.getBizType().getCode());
        record.setBizOrderNo(command.getBizOrderNo());
        record.setAmount(amount);
        record.setStatus(FreezeStatus.FROZEN.getCode());
        record.setLedgerId(ledger.getId());
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        try {
            walletFreezeRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            // idempotent freeze
        }
    }

    private void completeUnfreeze(LedgerCommand command, WalletLedger ledger) {
        WalletFreezeRecord record = walletFreezeRecordMapper.selectActiveByBizOrder(
                resolveFreezeLookupBizType(command), command.getBizOrderNo());
        if (record == null) {
            return;
        }
        walletFreezeRecordMapper.update(null, new UpdateWrapper<WalletFreezeRecord>()
                .eq("id", record.getId())
                .eq("status", FreezeStatus.FROZEN.getCode())
                .set("status", FreezeStatus.UNFROZEN.getCode())
                .set("unfreeze_ledger_id", ledger.getId())
                .set("updated_at", LocalDateTime.now()));
    }

    private void markFreezeDebited(LedgerCommand command, WalletLedger ledger) {
        WalletFreezeRecord record = walletFreezeRecordMapper.selectActiveByBizOrder(
                resolveFreezeLookupBizType(command), command.getBizOrderNo());
        if (record == null) {
            return;
        }
        walletFreezeRecordMapper.update(null, new UpdateWrapper<WalletFreezeRecord>()
                .eq("id", record.getId())
                .eq("status", FreezeStatus.FROZEN.getCode())
                .set("status", FreezeStatus.DEBITED.getCode())
                .set("unfreeze_ledger_id", ledger.getId())
                .set("updated_at", LocalDateTime.now()));
    }

    private void requireActiveFreezeRecord(LedgerCommand command) {
        if (command.getBizType() != LedgerBizType.CASINO_SETTLE
                && command.getBizType() != LedgerBizType.SPORT_SETTLE) {
            return;
        }
        WalletFreezeRecord record = walletFreezeRecordMapper.selectActiveByBizOrder(
                resolveFreezeLookupBizType(command), command.getBizOrderNo());
        if (record == null) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "冻结记录未就绪，请稍后重试");
        }
    }

    private String resolveFreezeLookupBizType(LedgerCommand command) {
        return switch (command.getBizType()) {
            case SPORT_SETTLE -> LedgerBizType.SPORT_BET.getCode();
            case CASINO_SETTLE -> LedgerBizType.CASINO_BET.getCode();
            default -> command.getBizType().getCode();
        };
    }

    private boolean isDirectDebit(LedgerBizType bizType) {
        return bizType == LedgerBizType.SLOT_SPIN
                || bizType == LedgerBizType.LOTTERY_BET
                || bizType == LedgerBizType.MANUAL_ADJUST;
    }

    private LedgerBizType resolveSettleBizType(LedgerBizType original) {
        return switch (original) {
            case SPORT_BET, SPORT_SETTLE -> LedgerBizType.SPORT_SETTLE;
            case CASINO_BET, CASINO_SETTLE -> LedgerBizType.CASINO_SETTLE;
            case SLOT_SPIN -> LedgerBizType.SLOT_REWARD;
            case LOTTERY_BET -> LedgerBizType.LOTTERY_REWARD;
            default -> original;
        };
    }

    private WalletLedger buildLedger(LedgerCommand command, WalletAccount account,
                                   LedgerContext ctx, LedgerDirection direction) {
        WalletLedger ledger = new WalletLedger();
        ledger.setLedgerNo("LG" + snowflakeIdGenerator.nextId());
        ledger.setAccountId(account.getId());
        ledger.setUserId(account.getUserId());
        ledger.setBizType(command.getBizType().getCode());
        ledger.setBizOrderNo(command.getBizOrderNo());
        ledger.setDirection(direction.getCode());
        ledger.setAmount(ctx.amount);
        ledger.setBeforeAvailable(ctx.beforeAvailable);
        ledger.setAfterAvailable(ctx.afterAvailable);
        ledger.setBeforeFrozen(ctx.beforeFrozen);
        ledger.setAfterFrozen(ctx.afterFrozen);
        ledger.setRemark(command.getRemark());
        ledger.setOperatorId(command.getOperatorId());
        ledger.setCreatedAt(LocalDateTime.now());
        return ledger;
    }

    private LedgerResult buildResultFromLedger(WalletLedger ledger, boolean duplicate) {
        WalletAccount account = walletAccountService.getById(ledger.getAccountId());
        return LedgerResult.builder()
                .success(true)
                .duplicate(duplicate)
                .ledgerNo(ledger.getLedgerNo())
                .ledgerId(ledger.getId())
                .accountId(ledger.getAccountId())
                .userId(ledger.getUserId())
                .bizType(LedgerBizType.valueOf(ledger.getBizType()))
                .bizOrderNo(ledger.getBizOrderNo())
                .direction(LedgerDirection.valueOf(ledger.getDirection()))
                .amount(ledger.getAmount())
                .availableBalance(account.getAvailableBalance())
                .frozenBalance(account.getFrozenBalance())
                .message(duplicate ? "duplicate" : "success")
                .build();
    }

    private void validateCommand(LedgerCommand command) {
        if (command.getIdempotentKey() == null || command.getIdempotentKey().isBlank()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "idempotentKey不能为空");
        }
        if (command.getUserId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "userId不能为空");
        }
        if (command.getBizType() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "bizType不能为空");
        }
        if (command.getBizOrderNo() == null || command.getBizOrderNo().isBlank()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "bizOrderNo不能为空");
        }
    }

    private LedgerCommand copyCommand(LedgerCommand source) {
        LedgerCommand target = new LedgerCommand();
        target.setUserId(source.getUserId());
        target.setAccountId(source.getAccountId());
        target.setAccountType(source.getAccountType());
        target.setCurrency(source.getCurrency());
        target.setChainType(source.getChainType());
        target.setBizType(source.getBizType());
        target.setRemark(source.getRemark());
        target.setOperatorId(source.getOperatorId());
        return target;
    }

    private enum OperationType {
        CREDIT, DIRECT_DEBIT, FREEZE, UNFREEZE, WITHDRAW_DEBIT, SETTLE_LOSE
    }

    private static class LedgerContext {
        private final WalletAccount account;
        private final BigDecimal amount;
        private final LedgerDirection direction;
        private final OperationType operationType;
        private BigDecimal beforeAvailable;
        private BigDecimal beforeFrozen;
        private BigDecimal afterAvailable;
        private BigDecimal afterFrozen;

        private LedgerContext(WalletAccount account, BigDecimal amount,
                            LedgerDirection direction, OperationType operationType) {
            this.account = account;
            this.amount = amount;
            this.direction = direction;
            this.operationType = operationType;
        }
    }
}
