package com.sportbet.crypto.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.crypto.domain.dto.CryptoHistoryQueryDTO;
import com.sportbet.crypto.domain.dto.CryptoMockRechargeDTO;
import com.sportbet.crypto.domain.dto.CryptoRechargeCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawDTO;
import com.sportbet.crypto.domain.entity.BlockchainTx;
import com.sportbet.crypto.domain.entity.CryptoAddress;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import com.sportbet.crypto.domain.enums.BlockchainTxStatus;
import com.sportbet.crypto.domain.enums.BlockchainTxType;
import com.sportbet.crypto.domain.enums.ChainType;
import com.sportbet.crypto.domain.enums.CryptoRechargeStatus;
import com.sportbet.crypto.domain.enums.CryptoWithdrawStatus;
import com.sportbet.crypto.domain.vo.CryptoAddressVO;
import com.sportbet.crypto.domain.vo.CryptoCallbackVO;
import com.sportbet.crypto.domain.vo.CryptoMockRechargeVO;
import com.sportbet.crypto.domain.vo.CryptoRechargeVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawCreateVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawVO;
import com.sportbet.crypto.mapper.BlockchainTxMapper;
import com.sportbet.crypto.mapper.CryptoAddressMapper;
import com.sportbet.crypto.mapper.CryptoRechargeMapper;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.crypto.mq.CryptoMessage;
import com.sportbet.crypto.mq.CryptoMqProducer;
import com.sportbet.crypto.properties.CryptoProperties;
import com.sportbet.crypto.service.CryptoService;
import com.sportbet.crypto.util.CryptoAddressGenerator;
import com.sportbet.crypto.util.CryptoAmountUtil;
import com.sportbet.crypto.util.CryptoSignUtil;
import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CryptoServiceImpl implements CryptoService {

    private final CryptoAddressMapper cryptoAddressMapper;
    private final CryptoRechargeMapper cryptoRechargeMapper;
    private final CryptoWithdrawMapper cryptoWithdrawMapper;
    private final BlockchainTxMapper blockchainTxMapper;
    private final LedgerService ledgerService;
    private final WalletAccountService walletAccountService;
    private final CryptoProperties cryptoProperties;
    private final CryptoMqProducer cryptoMqProducer;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;
    private final Environment environment;

    public CryptoServiceImpl(CryptoAddressMapper cryptoAddressMapper,
                             CryptoRechargeMapper cryptoRechargeMapper,
                             CryptoWithdrawMapper cryptoWithdrawMapper,
                             BlockchainTxMapper blockchainTxMapper,
                             LedgerService ledgerService,
                             WalletAccountService walletAccountService,
                             CryptoProperties cryptoProperties,
                             CryptoMqProducer cryptoMqProducer,
                             SnowflakeIdGenerator snowflakeIdGenerator,
                             ObjectMapper objectMapper,
                             Environment environment) {
        this.cryptoAddressMapper = cryptoAddressMapper;
        this.cryptoRechargeMapper = cryptoRechargeMapper;
        this.cryptoWithdrawMapper = cryptoWithdrawMapper;
        this.blockchainTxMapper = blockchainTxMapper;
        this.ledgerService = ledgerService;
        this.walletAccountService = walletAccountService;
        this.cryptoProperties = cryptoProperties;
        this.cryptoMqProducer = cryptoMqProducer;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
        this.environment = environment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CryptoAddressVO getAddress(Long userId, String chainTypeCode) {
        ChainType chainType = parseChain(chainTypeCode);
        CryptoAddress address = cryptoAddressMapper.selectByUserAndChain(userId, chainType.getCode());
        if (address == null) {
            address = new CryptoAddress();
            address.setUserId(userId);
            address.setChainType(chainType.getCode());
            address.setAddress(CryptoAddressGenerator.generate(userId, chainType, snowflakeIdGenerator.nextId()));
            address.setDerivationPath("m/44'/195'/0'/0/" + userId);
            address.setStatus(1);
            address.setCreatedAt(LocalDateTime.now());
            cryptoAddressMapper.insert(address);
        }
        return CryptoAddressVO.builder()
                .chainType(chainType.getCode())
                .address(address.getAddress())
                .requiredConfirmations(requiredConfirmations(chainType))
                .currency("USDT")
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CryptoWithdrawCreateVO createWithdraw(Long userId, CryptoWithdrawDTO request) {
        ChainType chainType = parseChain(request.getChainType());
        BigDecimal amount = CryptoAmountUtil.normalize(request.getAmount());
        BigDecimal fee = withdrawFee(chainType);
        BigDecimal total = amount.add(fee);

        BalanceVO balance = walletAccountService.queryBalance(buildBalanceQuery(userId, chainType.getCode()));
        if (balance.getAvailableBalance().compareTo(total) < 0) {
            throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH);
        }
        if (cryptoProperties.getHotWalletBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "热钱包余额不足");
        }

        String withdrawNo = "UW" + snowflakeIdGenerator.nextId();
        CryptoWithdraw withdraw = new CryptoWithdraw();
        withdraw.setWithdrawNo(withdrawNo);
        withdraw.setUserId(userId);
        withdraw.setChainType(chainType.getCode());
        withdraw.setToAddress(request.getToAddress());
        withdraw.setAmount(amount);
        withdraw.setFee(fee);
        withdraw.setActualAmount(amount);
        withdraw.setStatus(CryptoWithdrawStatus.PENDING_AUDIT.getCode());
        withdraw.setCreatedAt(LocalDateTime.now());
        withdraw.setUpdatedAt(LocalDateTime.now());
        cryptoWithdrawMapper.insert(withdraw);

        LedgerCommand freezeCmd = buildLedgerCommand(userId, chainType.getCode(), withdrawNo,
                total, "CRYPTO:FREEZE:" + withdrawNo, LedgerBizType.USDT_WITHDRAW);
        LedgerResult freezeResult = ledgerService.freeze(freezeCmd);

        withdraw.setStatus(CryptoWithdrawStatus.BROADCASTING.getCode());
        withdraw.setFreezeLedgerId(freezeResult.getLedgerId());
        withdraw.setUpdatedAt(LocalDateTime.now());
        cryptoWithdrawMapper.updateById(withdraw);

        publishWithdrawEvent(withdrawNo, userId, chainType.getCode(), amount, "WITHDRAW_CREATED");
        return CryptoWithdrawCreateVO.builder()
                .withdrawNo(withdrawNo)
                .chainType(chainType.getCode())
                .amount(amount)
                .fee(fee)
                .actualAmount(amount)
                .status(withdraw.getStatus())
                .build();
    }

    @Override
    public PageResult<CryptoRechargeVO> rechargeHistory(Long userId, CryptoHistoryQueryDTO query) {
        LambdaQueryWrapper<CryptoRecharge> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CryptoRecharge::getUserId, userId);
        if (StringUtils.hasText(query.getChainType())) {
            wrapper.eq(CryptoRecharge::getChainType, query.getChainType());
        }
        wrapper.orderByDesc(CryptoRecharge::getCreatedAt);
        Page<CryptoRecharge> page = cryptoRechargeMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<CryptoRechargeVO> records = page.getRecords().stream()
                .map(this::toRechargeVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<CryptoWithdrawVO> withdrawHistory(Long userId, CryptoHistoryQueryDTO query) {
        LambdaQueryWrapper<CryptoWithdraw> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CryptoWithdraw::getUserId, userId);
        if (StringUtils.hasText(query.getChainType())) {
            wrapper.eq(CryptoWithdraw::getChainType, query.getChainType());
        }
        wrapper.orderByDesc(CryptoWithdraw::getCreatedAt);
        Page<CryptoWithdraw> page = cryptoWithdrawMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<CryptoWithdrawVO> records = page.getRecords().stream()
                .map(this::toWithdrawVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CryptoMockRechargeVO mockRecharge(Long userId, CryptoMockRechargeDTO request) {
        assertDevProfile();

        ChainType chainType = parseChain(request.getChainType());
        BigDecimal amount = CryptoAmountUtil.normalize(request.getAmount());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "充值金额必须大于0");
        }

        CryptoAddressVO addressVO = getAddress(userId, chainType.getCode());
        int required = requiredConfirmations(chainType);
        String timestamp = String.valueOf(System.currentTimeMillis());

        CryptoRechargeCallbackDTO callback = new CryptoRechargeCallbackDTO();
        callback.setAddress(addressVO.getAddress());
        callback.setTxHash(request.getTxHash());
        callback.setChain(chainType.getCode());
        callback.setAmount(amount);
        callback.setConfirmations(required);
        callback.setStatus("SUCCESS");
        callback.setTimestamp(timestamp);
        String content = CryptoSignUtil.buildSignContent(
                callback.getAddress(), callback.getTxHash(), callback.getChain(),
                callback.getAmount(), callback.getConfirmations(), callback.getStatus(), callback.getTimestamp());
        callback.setSign(CryptoSignUtil.sign(cryptoProperties.getApiKey(), content));

        handleRechargeCallback(callback);

        CryptoRecharge recharge = cryptoRechargeMapper.selectByTxHash(request.getTxHash());
        CryptoRechargeStatus status = recharge != null
                ? CryptoRechargeStatus.fromCode(recharge.getStatus())
                : CryptoRechargeStatus.CREDITED;
        return CryptoMockRechargeVO.builder()
                .rechargeNo(recharge != null ? recharge.getRechargeNo() : null)
                .chainType(chainType.getCode())
                .txHash(request.getTxHash())
                .amount(amount)
                .status(recharge != null ? recharge.getStatus() : CryptoRechargeStatus.CREDITED.getCode())
                .statusDesc(status.getDesc())
                .ledgerId(recharge != null ? recharge.getLedgerId() : null)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CryptoCallbackVO handleRechargeCallback(CryptoRechargeCallbackDTO request) {
        verifySign(request.getAddress(), request.getTxHash(), request.getChain(),
                request.getAmount(), request.getConfirmations(), request.getStatus(), request.getTimestamp(),
                request.getSign());

        ChainType chainType = parseChain(request.getChain());
        CryptoAddress address = cryptoAddressMapper.selectByAddress(request.getAddress());
        if (address == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "充值地址不存在");
        }
        if (!chainType.getCode().equalsIgnoreCase(address.getChainType())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "链类型与地址不匹配");
        }

        int required = requiredConfirmations(chainType);
        CryptoRecharge recharge = cryptoRechargeMapper.selectByTxHashForUpdate(request.getTxHash());

        if (recharge != null && recharge.getStatus() == CryptoRechargeStatus.CREDITED.getCode()) {
            return successResponse();
        }

        if (recharge == null) {
            recharge = new CryptoRecharge();
            recharge.setRechargeNo("UR" + snowflakeIdGenerator.nextId());
            recharge.setUserId(address.getUserId());
            recharge.setAddressId(address.getId());
            recharge.setChainType(chainType.getCode());
            recharge.setTxHash(request.getTxHash());
            recharge.setToAddress(request.getAddress());
            recharge.setAmount(CryptoAmountUtil.normalize(request.getAmount()));
            recharge.setConfirmations(request.getConfirmations());
            recharge.setRequiredConfirmations(required);
            recharge.setStatus(resolveRechargeStatus(request.getConfirmations(), required, request.getStatus()));
            recharge.setCreatedAt(LocalDateTime.now());
            recharge.setUpdatedAt(LocalDateTime.now());
            try {
                cryptoRechargeMapper.insert(recharge);
                saveBlockchainTx(request, recharge.getRechargeNo(), BlockchainTxType.RECHARGE);
            } catch (DuplicateKeyException ex) {
                recharge = cryptoRechargeMapper.selectByTxHash(request.getTxHash());
                if (recharge != null && recharge.getStatus() == CryptoRechargeStatus.CREDITED.getCode()) {
                    return successResponse();
                }
            }
        } else {
            recharge.setConfirmations(request.getConfirmations());
            recharge.setStatus(resolveRechargeStatus(request.getConfirmations(), required, request.getStatus()));
            recharge.setUpdatedAt(LocalDateTime.now());
            cryptoRechargeMapper.updateById(recharge);
            updateBlockchainTx(request.getTxHash(), request.getConfirmations(), request.getStatus());
        }

        publishRechargeEvent(recharge);
        publishConfirmationEvent(recharge);

        if (recharge.getConfirmations() < required) {
            return successResponse();
        }
        if (!"SUCCESS".equalsIgnoreCase(request.getStatus())) {
            recharge.setStatus(CryptoRechargeStatus.ABNORMAL.getCode());
            cryptoRechargeMapper.updateById(recharge);
            return successResponse();
        }
        if (recharge.getStatus() == CryptoRechargeStatus.CREDITED.getCode()) {
            return successResponse();
        }

        creditRecharge(recharge);
        return successResponse();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CryptoCallbackVO handleWithdrawCallback(CryptoWithdrawCallbackDTO request) {
        if (!request.hasCallbackAddress()) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "address或toAddress不能为空");
        }
        String callbackAddress = request.resolveCallbackAddress();
        verifyWithdrawSign(callbackAddress, request.getTxHash(), request.getChain(),
                request.getAmount(), request.getConfirmations(), request.getStatus(), request.getTimestamp(),
                request.getSign());

        ChainType chainType = parseChain(request.getChain());
        int required = requiredConfirmations(chainType);

        CryptoWithdraw withdraw = resolveWithdraw(request);
        if (withdraw == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (withdraw.getStatus() == CryptoWithdrawStatus.SUCCESS.getCode()) {
            return successResponse();
        }
        if (!chainType.getCode().equalsIgnoreCase(withdraw.getChainType())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "链类型错误");
        }

        withdraw = cryptoWithdrawMapper.selectByWithdrawNoForUpdate(withdraw.getWithdrawNo());
        if (withdraw.getTxHash() != null && withdraw.getTxHash().equals(request.getTxHash())
                && withdraw.getStatus() == CryptoWithdrawStatus.SUCCESS.getCode()) {
            return successResponse();
        }

        withdraw.setTxHash(request.getTxHash());
        withdraw.setUpdatedAt(LocalDateTime.now());

        if (request.getConfirmations() < required) {
            withdraw.setStatus(CryptoWithdrawStatus.BROADCASTING.getCode());
            cryptoWithdrawMapper.updateById(withdraw);
            publishConfirmationEvent(withdraw.getWithdrawNo(), chainType.getCode(), request.getConfirmations());
            return successResponse();
        }

        BigDecimal totalFrozen = withdraw.getAmount().add(withdraw.getFee());
        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {
            LedgerCommand settleCmd = buildLedgerCommand(withdraw.getUserId(), chainType.getCode(),
                    withdraw.getWithdrawNo(), totalFrozen,
                    "CRYPTO:SETTLE:" + withdraw.getWithdrawNo(), LedgerBizType.USDT_WITHDRAW);
            settleCmd.setSettleType(SettleType.LOSE);
            LedgerResult settleResult = ledgerService.settle(settleCmd);

            withdraw.setStatus(CryptoWithdrawStatus.SUCCESS.getCode());
            withdraw.setDebitLedgerId(settleResult.getLedgerId());
            cryptoWithdrawMapper.updateById(withdraw);
            saveBlockchainTx(request, withdraw.getWithdrawNo(), BlockchainTxType.WITHDRAW);
            publishWithdrawEvent(withdraw.getWithdrawNo(), withdraw.getUserId(), chainType.getCode(),
                    withdraw.getAmount(), "WITHDRAW_SUCCESS");
        } else {
            LedgerCommand unfreezeCmd = buildLedgerCommand(withdraw.getUserId(), chainType.getCode(),
                    withdraw.getWithdrawNo(), totalFrozen,
                    "CRYPTO:UNFREEZE:" + withdraw.getWithdrawNo(), LedgerBizType.USDT_WITHDRAW);
            ledgerService.unfreeze(unfreezeCmd);

            withdraw.setStatus(CryptoWithdrawStatus.FAILED.getCode());
            withdraw.setFailReason("链上广播失败");
            cryptoWithdrawMapper.updateById(withdraw);
            publishWithdrawEvent(withdraw.getWithdrawNo(), withdraw.getUserId(), chainType.getCode(),
                    withdraw.getAmount(), "WITHDRAW_FAILED");
        }
        return successResponse();
    }

    private void creditRecharge(CryptoRecharge recharge) {
        LedgerCommand command = buildLedgerCommand(recharge.getUserId(), recharge.getChainType(),
                recharge.getRechargeNo(), recharge.getAmount(),
                "CRYPTO:RECHARGE:" + recharge.getTxHash(), LedgerBizType.USDT_RECHARGE);
        command.setBizOrderNo(recharge.getRechargeNo());
        LedgerResult result = ledgerService.recharge(command);

        recharge.setStatus(CryptoRechargeStatus.CREDITED.getCode());
        recharge.setLedgerId(result.getLedgerId());
        recharge.setConfirmedAt(LocalDateTime.now());
        recharge.setUpdatedAt(LocalDateTime.now());
        cryptoRechargeMapper.updateById(recharge);
        publishRechargeEvent(recharge);
    }

    private CryptoWithdraw resolveWithdraw(CryptoWithdrawCallbackDTO request) {
        if (StringUtils.hasText(request.getWithdrawNo())) {
            return cryptoWithdrawMapper.selectByWithdrawNo(request.getWithdrawNo());
        }
        CryptoWithdraw byTx = cryptoWithdrawMapper.selectByTxHash(request.getTxHash());
        if (byTx != null) {
            return byTx;
        }
        LambdaQueryWrapper<CryptoWithdraw> wrapper = new LambdaQueryWrapper<>();
        String callbackAddress = request.resolveCallbackAddress();
        wrapper.eq(CryptoWithdraw::getToAddress, callbackAddress)
                .eq(CryptoWithdraw::getChainType, request.getChain())
                .eq(CryptoWithdraw::getAmount, CryptoAmountUtil.normalize(request.getAmount()))
                .in(CryptoWithdraw::getStatus,
                        CryptoWithdrawStatus.PENDING_AUDIT.getCode(),
                        CryptoWithdrawStatus.BROADCASTING.getCode(),
                        CryptoWithdrawStatus.APPROVED.getCode())
                .orderByDesc(CryptoWithdraw::getCreatedAt)
                .last("LIMIT 1");
        return cryptoWithdrawMapper.selectOne(wrapper);
    }

    private void verifySign(String address, String txHash, String chain, BigDecimal amount,
                            Integer confirmations, String status, String timestamp, String sign) {
        if (!CryptoSignUtil.verifyCallbackSign(cryptoProperties.getApiKey(), address, txHash, chain,
                amount, confirmations, status, timestamp, sign)) {
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
    }

    private void verifyWithdrawSign(String address, String txHash, String chain, BigDecimal amount,
                                    Integer confirmations, String status, String timestamp, String sign) {
        verifySign(address, txHash, chain, amount, confirmations, status, timestamp, sign);
    }

    private int requiredConfirmations(ChainType chainType) {
        return switch (chainType) {
            case TRC20 -> cryptoProperties.getTrc20Confirmations();
            case ERC20 -> cryptoProperties.getErc20Confirmations();
            case BEP20 -> cryptoProperties.getBep20Confirmations();
        };
    }

    private BigDecimal withdrawFee(ChainType chainType) {
        return switch (chainType) {
            case TRC20 -> cryptoProperties.getWithdrawFeeTrc20();
            case ERC20 -> cryptoProperties.getWithdrawFeeErc20();
            case BEP20 -> cryptoProperties.getWithdrawFeeBep20();
        };
    }

    private ChainType parseChain(String chain) {
        try {
            return ChainType.fromCode(chain);
        } catch (IllegalArgumentException ex) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, ex.getMessage());
        }
    }

    private int resolveRechargeStatus(int confirmations, int required, String status) {
        if (!"SUCCESS".equalsIgnoreCase(status)) {
            return CryptoRechargeStatus.ABNORMAL.getCode();
        }
        if (confirmations >= required) {
            return CryptoRechargeStatus.CONFIRMING.getCode();
        }
        return confirmations > 0 ? CryptoRechargeStatus.CONFIRMING.getCode() : CryptoRechargeStatus.PENDING.getCode();
    }

    private LedgerCommand buildLedgerCommand(Long userId, String chainType, String bizOrderNo,
                                             BigDecimal amount, String idempotentKey, LedgerBizType bizType) {
        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey(idempotentKey);
        command.setUserId(userId);
        command.setAccountType(AccountType.USDT);
        command.setCurrency("USDT");
        command.setChainType(chainType);
        command.setBizType(bizType);
        command.setBizOrderNo(bizOrderNo);
        command.setAmount(amount);
        return command;
    }

    private BalanceQueryDTO buildBalanceQuery(Long userId, String chainType) {
        BalanceQueryDTO query = new BalanceQueryDTO();
        query.setUserId(userId);
        query.setAccountType(AccountType.USDT);
        query.setCurrency("USDT");
        query.setChainType(chainType);
        return query;
    }

    private void saveBlockchainTx(CryptoRechargeCallbackDTO request, String bizNo, BlockchainTxType txType) {
        BlockchainTx tx = new BlockchainTx();
        tx.setTxHash(request.getTxHash());
        tx.setChainType(request.getChain());
        tx.setTxType(txType.getCode());
        tx.setBizNo(bizNo);
        tx.setToAddress(request.getAddress());
        tx.setAmount(CryptoAmountUtil.normalize(request.getAmount()));
        tx.setConfirmations(request.getConfirmations());
        tx.setStatus(request.getConfirmations() >= requiredConfirmations(parseChain(request.getChain()))
                ? BlockchainTxStatus.CONFIRMED.getCode() : BlockchainTxStatus.PENDING.getCode());
        tx.setRawData(toJson(request));
        tx.setCreatedAt(LocalDateTime.now());
        tx.setUpdatedAt(LocalDateTime.now());
        try {
            blockchainTxMapper.insert(tx);
        } catch (DuplicateKeyException ignored) {
            // idempotent
        }
    }

    private void saveBlockchainTx(CryptoWithdrawCallbackDTO request, String bizNo, BlockchainTxType txType) {
        BlockchainTx tx = new BlockchainTx();
        tx.setTxHash(request.getTxHash());
        tx.setChainType(request.getChain());
        tx.setTxType(txType.getCode());
        tx.setBizNo(bizNo);
        tx.setFromAddress(request.getAddress());
        tx.setToAddress(request.getAddress());
        tx.setAmount(CryptoAmountUtil.normalize(request.getAmount()));
        tx.setConfirmations(request.getConfirmations());
        tx.setStatus(BlockchainTxStatus.CONFIRMED.getCode());
        tx.setRawData(toJson(request));
        tx.setCreatedAt(LocalDateTime.now());
        tx.setUpdatedAt(LocalDateTime.now());
        try {
            blockchainTxMapper.insert(tx);
        } catch (DuplicateKeyException ignored) {
            // idempotent
        }
    }

    private void updateBlockchainTx(String txHash, int confirmations, String status) {
        BlockchainTx tx = blockchainTxMapper.selectByTxHash(txHash);
        if (tx == null) {
            return;
        }
        tx.setConfirmations(confirmations);
        if ("SUCCESS".equalsIgnoreCase(status) && confirmations > 0) {
            tx.setStatus(BlockchainTxStatus.CONFIRMED.getCode());
        }
        tx.setUpdatedAt(LocalDateTime.now());
        blockchainTxMapper.updateById(tx);
    }

    private void publishRechargeEvent(CryptoRecharge recharge) {
        CryptoMessage message = new CryptoMessage();
        message.setEventType("RECHARGE");
        message.setBizNo(recharge.getRechargeNo());
        message.setTxHash(recharge.getTxHash());
        message.setUserId(recharge.getUserId());
        message.setChainType(recharge.getChainType());
        message.setAmount(recharge.getAmount());
        message.setConfirmations(recharge.getConfirmations());
        cryptoMqProducer.publishRecharge(message);
    }

    private void publishWithdrawEvent(String withdrawNo, Long userId, String chainType,
                                      BigDecimal amount, String eventType) {
        CryptoMessage message = new CryptoMessage();
        message.setEventType(eventType);
        message.setBizNo(withdrawNo);
        message.setUserId(userId);
        message.setChainType(chainType);
        message.setAmount(amount);
        cryptoMqProducer.publishWithdraw(message);
    }

    private void publishConfirmationEvent(CryptoRecharge recharge) {
        CryptoMessage message = new CryptoMessage();
        message.setEventType("CONFIRMATION_UPDATE");
        message.setBizNo(recharge.getRechargeNo());
        message.setTxHash(recharge.getTxHash());
        message.setConfirmations(recharge.getConfirmations());
        cryptoMqProducer.publishConfirmation(message);
    }

    private void publishConfirmationEvent(String withdrawNo, String chainType, int confirmations) {
        CryptoMessage message = new CryptoMessage();
        message.setEventType("CONFIRMATION_UPDATE");
        message.setBizNo(withdrawNo);
        message.setChainType(chainType);
        message.setConfirmations(confirmations);
        cryptoMqProducer.publishConfirmation(message);
    }

    private CryptoRechargeVO toRechargeVO(CryptoRecharge recharge) {
        CryptoRechargeStatus status = CryptoRechargeStatus.fromCode(recharge.getStatus());
        return CryptoRechargeVO.builder()
                .rechargeNo(recharge.getRechargeNo())
                .chainType(recharge.getChainType())
                .txHash(recharge.getTxHash())
                .amount(recharge.getAmount())
                .confirmations(recharge.getConfirmations())
                .requiredConfirmations(recharge.getRequiredConfirmations())
                .status(recharge.getStatus())
                .statusDesc(status.getDesc())
                .ledgerId(recharge.getLedgerId())
                .confirmedAt(recharge.getConfirmedAt())
                .createdAt(recharge.getCreatedAt())
                .build();
    }

    private CryptoWithdrawVO toWithdrawVO(CryptoWithdraw withdraw) {
        CryptoWithdrawStatus status = CryptoWithdrawStatus.fromCode(withdraw.getStatus());
        return CryptoWithdrawVO.builder()
                .withdrawNo(withdraw.getWithdrawNo())
                .chainType(withdraw.getChainType())
                .toAddress(withdraw.getToAddress())
                .amount(withdraw.getAmount())
                .fee(withdraw.getFee())
                .actualAmount(withdraw.getActualAmount())
                .txHash(withdraw.getTxHash())
                .status(withdraw.getStatus())
                .statusDesc(status.getDesc())
                .failReason(withdraw.getFailReason())
                .createdAt(withdraw.getCreatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return obj.toString();
        }
    }

    private void assertDevProfile() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equalsIgnoreCase(profile) || "production".equalsIgnoreCase(profile)) {
                throw new BizException(ResultCodeEnum.FORBIDDEN, "模拟充值仅开发/测试环境可用");
            }
        }
    }

    private CryptoCallbackVO successResponse() {
        return CryptoCallbackVO.builder().code("SUCCESS").message("success").build();
    }
}
