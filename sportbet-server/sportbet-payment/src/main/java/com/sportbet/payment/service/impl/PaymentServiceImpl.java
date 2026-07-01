package com.sportbet.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.payment.domain.dto.DepositCreateDTO;
import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.domain.dto.PaymentHistoryQueryDTO;
import com.sportbet.payment.domain.dto.RechargeCreateDTO;
import com.sportbet.payment.domain.dto.ReconciliationQueryDTO;
import com.sportbet.payment.domain.dto.WithdrawCreateDTO;
import com.sportbet.payment.domain.entity.PaymentCallbackLog;
import com.sportbet.payment.domain.entity.PaymentChannel;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.entity.ReconciliationRecord;
import com.sportbet.payment.domain.enums.CallbackProcessStatus;
import com.sportbet.payment.domain.enums.CallbackType;
import com.sportbet.payment.domain.enums.PaymentChannelStatus;
import com.sportbet.payment.domain.enums.PaymentChannelType;
import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.domain.enums.ReconciliationStatus;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import com.sportbet.payment.domain.enums.WithdrawOrderStatus;
import com.sportbet.payment.domain.vo.DepositHistoryVO;
import com.sportbet.payment.domain.vo.DepositResultVO;
import com.sportbet.payment.domain.vo.PaymentCallbackVO;
import com.sportbet.payment.domain.vo.PaymentChannelVO;
import com.sportbet.payment.domain.vo.RechargeCreateVO;
import com.sportbet.payment.domain.vo.RechargeOrderVO;
import com.sportbet.payment.domain.vo.ReconciliationVO;
import com.sportbet.payment.domain.vo.WithdrawHistoryVO;
import com.sportbet.payment.domain.vo.WithdrawResultVO;
import com.sportbet.payment.mapper.PaymentCallbackLogMapper;
import com.sportbet.payment.mapper.PaymentChannelMapper;
import com.sportbet.payment.mapper.RechargeOrderMapper;
import com.sportbet.payment.mapper.ReconciliationRecordMapper;
import com.sportbet.payment.properties.PaymentProperties;
import com.sportbet.payment.mq.PaymentMessage;
import com.sportbet.payment.mq.PaymentMqProducer;
import com.sportbet.payment.service.PaymentIdempotentService;
import com.sportbet.payment.service.PaymentService;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.payment.util.PaymentAmountUtil;
import com.sportbet.payment.util.PaymentSignUtil;
import com.sportbet.payment.util.PaymentStatusMapper;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.enums.RiskDecisionEnum;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.support.LedgerAuditSupport;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final int ORDER_EXPIRE_MINUTES = 30;
    private static final BigDecimal DEFAULT_DAILY_LIMIT = new BigDecimal("500000.0000");

    private final RechargeOrderMapper rechargeOrderMapper;
    private final WithdrawOrderMapper withdrawOrderMapper;
    private final PaymentChannelMapper paymentChannelMapper;
    private final PaymentCallbackLogMapper paymentCallbackLogMapper;
    private final ReconciliationRecordMapper reconciliationRecordMapper;
    private final LedgerService ledgerService;
    private final WalletAccountService walletAccountService;
    private final LedgerAuditSupport ledgerAuditSupport;
    private final RiskEngineService riskEngineService;
    private final OutboxService outboxService;
    private final PaymentIdempotentService idempotentService;
    private final PaymentMqProducer paymentMqProducer;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;
    private final PaymentProperties paymentProperties;

    public PaymentServiceImpl(RechargeOrderMapper rechargeOrderMapper,
                              WithdrawOrderMapper withdrawOrderMapper,
                              PaymentChannelMapper paymentChannelMapper,
                              PaymentCallbackLogMapper paymentCallbackLogMapper,
                              ReconciliationRecordMapper reconciliationRecordMapper,
                              LedgerService ledgerService,
                              WalletAccountService walletAccountService,
                              LedgerAuditSupport ledgerAuditSupport,
                              RiskEngineService riskEngineService,
                              OutboxService outboxService,
                              PaymentIdempotentService idempotentService,
                              PaymentMqProducer paymentMqProducer,
                              SnowflakeIdGenerator snowflakeIdGenerator,
                              ObjectMapper objectMapper,
                              PaymentProperties paymentProperties) {
        this.rechargeOrderMapper = rechargeOrderMapper;
        this.withdrawOrderMapper = withdrawOrderMapper;
        this.paymentChannelMapper = paymentChannelMapper;
        this.paymentCallbackLogMapper = paymentCallbackLogMapper;
        this.reconciliationRecordMapper = reconciliationRecordMapper;
        this.ledgerService = ledgerService;
        this.walletAccountService = walletAccountService;
        this.ledgerAuditSupport = ledgerAuditSupport;
        this.riskEngineService = riskEngineService;
        this.outboxService = outboxService;
        this.idempotentService = idempotentService;
        this.paymentMqProducer = paymentMqProducer;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
        this.paymentProperties = paymentProperties;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RechargeCreateVO createRecharge(Long userId, String clientIp, RechargeCreateDTO request) {
        RechargeCreateVO cached = idempotentService.getCachedRecharge(userId, request.getIdempotentKey());
        if (cached != null) {
            return cached;
        }

        PaymentChannel channel = paymentChannelMapper.selectByChannelCode(request.getChannelCode());
        validateChannel(channel);
        BigDecimal amount = PaymentAmountUtil.normalize(request.getAmount());
        validateAmount(channel, amount);
        validateDailyLimit(channel, userId, amount);

        String orderNo = "RO" + snowflakeIdGenerator.nextId();
        String channelOrderNo = "CH" + snowflakeIdGenerator.nextId();
        LocalDateTime expireAt = LocalDateTime.now().plusMinutes(ORDER_EXPIRE_MINUTES);

        RechargeOrder order = new RechargeOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setChannelId(channel.getId());
        order.setAmount(amount);
        order.setFee(PaymentAmountUtil.calcFee(amount, channel.getFeeRate()));
        order.setCurrency("CNY");
        order.setStatus(RechargeOrderStatus.PENDING.getCode());
        order.setChannelOrderNo(channelOrderNo);
        order.setPayUrl(buildMockPayUrl(channel, orderNo, channelOrderNo, amount));
        order.setExpireAt(expireAt);
        order.setClientIp(clientIp);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        rechargeOrderMapper.insert(order);

        RechargeCreateVO result = RechargeCreateVO.builder()
                .orderNo(orderNo)
                .payUrl(order.getPayUrl())
                .expireAt(expireAt)
                .build();
        idempotentService.cacheRecharge(userId, request.getIdempotentKey(), result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DepositResultVO createDeposit(Long userId, String clientIp, DepositCreateDTO request) {
        String channelCode = request.getChannel().trim().toUpperCase();
        PaymentChannel channel = paymentChannelMapper.selectByChannelCode(channelCode);
        validateChannel(channel);
        BigDecimal amount = PaymentAmountUtil.normalize(request.getAmount());
        validateAmount(channel, amount);
        validateDailyLimit(channel, userId, amount);

        String currency = StringUtils.hasText(request.getCurrency()) ? request.getCurrency().trim() : "CNY";
        String orderNo = "RO" + snowflakeIdGenerator.nextId();
        String channelOrderNo = "CH" + snowflakeIdGenerator.nextId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireAt = now.plusMinutes(ORDER_EXPIRE_MINUTES);

        RechargeOrder order = new RechargeOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setChannelId(channel.getId());
        order.setChannel(channelCode);
        order.setAmount(amount);
        order.setFee(PaymentAmountUtil.calcFee(amount, channel.getFeeRate()));
        order.setCurrency(currency);
        order.setStatus(RechargeOrderStatus.PENDING.getCode());
        order.setChannelOrderNo(channelOrderNo);
        order.setPayUrl(buildMockPayUrl(channel, orderNo, channelOrderNo, amount));
        order.setExpireAt(expireAt);
        order.setClientIp(clientIp);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        rechargeOrderMapper.insert(order);

        completeDepositSuccess(order, channel, clientIp);
        RechargeOrder refreshed = rechargeOrderMapper.selectByOrderNo(orderNo);

        return DepositResultVO.builder()
                .orderNo(refreshed.getOrderNo())
                .amount(refreshed.getAmount())
                .currency(refreshed.getCurrency())
                .channel(channelCode)
                .status(PaymentStatusMapper.toDepositStatus(refreshed.getStatus()))
                .createdAt(refreshed.getCreatedAt())
                .successAt(refreshed.getSuccessAt())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WithdrawResultVO createWithdraw(Long userId, String clientIp, WithdrawCreateDTO request) {
        BigDecimal amount = PaymentAmountUtil.normalize(request.getAmount());
        BalanceQueryDTO balanceQuery = new BalanceQueryDTO();
        balanceQuery.setUserId(userId);
        balanceQuery.setAccountType(AccountType.FIAT);
        balanceQuery.setCurrency("CNY");
        BalanceVO balance = walletAccountService.queryBalance(balanceQuery);
        if (balance.getAvailableBalance().compareTo(amount) < 0) {
            throw new BizException(ResultCodeEnum.BALANCE_NOT_ENOUGH);
        }

        evaluateWithdrawRisk(userId, amount, clientIp);

        String orderNo = "WO" + snowflakeIdGenerator.nextId();
        LocalDateTime now = LocalDateTime.now();

        WithdrawOrder order = new WithdrawOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAmount(amount);
        order.setFee(BigDecimal.ZERO);
        order.setActualAmount(amount);
        order.setCurrency("CNY");
        order.setStatus(WithdrawOrderStatus.PAYING.getCode());
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        withdrawOrderMapper.insert(order);

        LedgerCommand freezeCmd = buildWithdrawLedgerCommand(userId, orderNo, amount,
                "PAY-WD-FREEZE:" + orderNo, LedgerBizType.WITHDRAW);
        LedgerResult freezeResult = ledgerService.freeze(freezeCmd);
        order.setFreezeLedgerId(freezeResult.getLedgerId());
        order.setUpdatedAt(LocalDateTime.now());
        withdrawOrderMapper.updateById(order);

        LedgerCommand settleCmd = buildWithdrawLedgerCommand(userId, orderNo, amount,
                "PAY-WD-SETTLE:" + orderNo, LedgerBizType.WITHDRAW);
        settleCmd.setSettleType(SettleType.LOSE);
        LedgerResult debitResult = ledgerService.settle(settleCmd);

        order.setStatus(WithdrawOrderStatus.SUCCESS.getCode());
        order.setDebitLedgerId(debitResult.getLedgerId());
        order.setPaidAt(now);
        order.setSuccessAt(now);
        order.setUpdatedAt(now);
        withdrawOrderMapper.updateById(order);

        writeWithdrawAudit(debitResult);

        return WithdrawResultVO.builder()
                .orderNo(orderNo)
                .amount(amount)
                .status(PaymentStatusMapper.toWithdrawStatus(order.getStatus()))
                .createdAt(order.getCreatedAt())
                .successAt(order.getSuccessAt())
                .build();
    }

    @Override
    public PageResult<DepositHistoryVO> listDepositHistory(Long userId, PaymentHistoryQueryDTO query) {
        LambdaQueryWrapper<RechargeOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RechargeOrder::getUserId, userId);
        wrapper.orderByDesc(RechargeOrder::getCreatedAt);
        Page<RechargeOrder> page = rechargeOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<DepositHistoryVO> records = page.getRecords().stream()
                .map(this::toDepositHistoryVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<WithdrawHistoryVO> listWithdrawHistory(Long userId, PaymentHistoryQueryDTO query) {
        LambdaQueryWrapper<WithdrawOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WithdrawOrder::getUserId, userId);
        wrapper.orderByDesc(WithdrawOrder::getCreatedAt);
        Page<WithdrawOrder> page = withdrawOrderMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<WithdrawHistoryVO> records = page.getRecords().stream()
                .map(this::toWithdrawHistoryVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public RechargeOrderVO getOrder(String orderNo, Long userId) {
        RechargeOrder order = rechargeOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCodeEnum.FORBIDDEN);
        }
        PaymentChannel channel = paymentChannelMapper.selectById(order.getChannelId());
        return toOrderVO(order, channel);
    }

    @Override
    public List<PaymentChannelVO> listChannels() {
        return paymentChannelMapper.selectEnabledInboundChannels().stream()
                .map(this::toChannelVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentCallbackVO handleCallback(PaymentCallbackDTO request, String clientIp) {
        PaymentChannel channel = paymentChannelMapper.selectByMerchantId(request.getMerchantNo());
        String rawBody = toRawBody(request);
        String callbackId = request.getThirdOrderNo();

        PaymentCallbackLog existing = paymentCallbackLogMapper.selectByCallbackId(callbackId);
        if (existing != null && existing.getProcessStatus() != null
                && existing.getProcessStatus() == CallbackProcessStatus.PROCESSED.getCode()) {
            return successResponse();
        }

        boolean signValid = channel != null && verifySign(channel, request);
        PaymentCallbackLog log = buildCallbackLog(request, channel, rawBody, clientIp, signValid);
        try {
            paymentCallbackLogMapper.insert(log);
        } catch (DuplicateKeyException ex) {
            PaymentCallbackLog dup = paymentCallbackLogMapper.selectByCallbackId(callbackId);
            if (dup != null && dup.getProcessStatus() == CallbackProcessStatus.PROCESSED.getCode()) {
                return successResponse();
            }
            markCallback(dup, CallbackProcessStatus.DUPLICATE, "重复回调");
            return successResponse();
        }

        publishCallbackEvent(request, channel);

        if (!signValid) {
            markCallback(log, CallbackProcessStatus.FAILED, "验签失败");
            throw new BizException(ResultCodeEnum.SIGN_VERIFY_FAILED);
        }
        if (channel == null) {
            markCallback(log, CallbackProcessStatus.FAILED, "渠道不存在");
            throw new BizException(ResultCodeEnum.PAYMENT_CHANNEL_ERROR);
        }

        RechargeOrder order = rechargeOrderMapper.selectByOrderNoForUpdate(request.getOrderNo());
        if (order == null) {
            markCallback(log, CallbackProcessStatus.FAILED, "订单不存在");
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        if (order.getStatus() == RechargeOrderStatus.SUCCESS.getCode()) {
            markCallback(log, CallbackProcessStatus.DUPLICATE, "订单已成功");
            return successResponse();
        }
        if (order.getExpireAt() != null && order.getExpireAt().isBefore(LocalDateTime.now())) {
            order.setStatus(RechargeOrderStatus.TIMEOUT.getCode());
            order.setUpdatedAt(LocalDateTime.now());
            rechargeOrderMapper.updateById(order);
            markCallback(log, CallbackProcessStatus.FAILED, "订单超时");
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "订单已超时");
        }
        if (!PaymentAmountUtil.equals(order.getAmount(), request.getAmount())) {
            markCallback(log, CallbackProcessStatus.FAILED, "金额不一致");
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "回调金额与订单金额不一致");
        }

        if (!"SUCCESS".equalsIgnoreCase(request.getStatus())) {
            order.setStatus(RechargeOrderStatus.FAIL.getCode());
            order.setUpdatedAt(LocalDateTime.now());
            rechargeOrderMapper.updateById(order);
            markCallback(log, CallbackProcessStatus.PROCESSED, "支付失败");
            return successResponse();
        }

        // 用户充值金额全额入账；渠道手续费仅记录在 order.fee，由平台承担
        BigDecimal actualAmount = PaymentAmountUtil.normalize(order.getAmount());

        LedgerCommand command = new LedgerCommand();
        command.setIdempotentKey("PAYMENT:CB:" + callbackId);
        command.setUserId(order.getUserId());
        command.setAccountType(AccountType.FIAT);
        command.setCurrency(order.getCurrency());
        command.setBizType(LedgerBizType.RECHARGE);
        command.setBizOrderNo(order.getOrderNo());
        command.setAmount(actualAmount);
        command.setRemark("法币充值入账");

        LedgerResult ledgerResult;
        try {
            ledgerResult = ledgerService.recharge(command);
        } catch (Exception ex) {
            markCallback(log, CallbackProcessStatus.FAILED, "入账失败:" + ex.getMessage());
            throw ex;
        }

        order.setStatus(RechargeOrderStatus.SUCCESS.getCode());
        order.setActualAmount(actualAmount);
        order.setPaidAt(LocalDateTime.now());
        order.setSuccessAt(order.getPaidAt());
        order.setLedgerId(ledgerResult.getLedgerId());
        order.setUpdatedAt(LocalDateTime.now());
        rechargeOrderMapper.updateById(order);

        writeRechargeAudit(ledgerResult);
        savePaymentSuccessOutbox(order, ledgerResult.getLedgerId());

        markCallback(log, CallbackProcessStatus.PROCESSED, null);
        publishSuccessEvent(order, channel, callbackId, ledgerResult.getLedgerId());
        publishReconciliationEvent(order, channel);
        return successResponse();
    }

    private void completeDepositSuccess(RechargeOrder order, PaymentChannel channel, String clientIp) {
        String callbackId = "MOCK-" + snowflakeIdGenerator.nextId();
        PaymentCallbackDTO callback = buildMockCallback(channel, order, callbackId);
        handleCallback(callback, clientIp);
    }

    private PaymentCallbackDTO buildMockCallback(PaymentChannel channel, RechargeOrder order, String callbackId) {
        PaymentCallbackDTO dto = new PaymentCallbackDTO();
        dto.setMerchantNo(channel.getMerchantId());
        dto.setOrderNo(order.getOrderNo());
        dto.setThirdOrderNo(callbackId);
        dto.setAmount(order.getAmount());
        dto.setStatus("SUCCESS");
        dto.setTimestamp(String.valueOf(System.currentTimeMillis() / 1000));
        String content = PaymentSignUtil.buildSignContent(
                dto.getMerchantNo(), dto.getOrderNo(), dto.getThirdOrderNo(),
                dto.getAmount(), dto.getStatus(), dto.getTimestamp());
        dto.setSign(PaymentSignUtil.sign(channel.getApiKey(), content));
        return dto;
    }

    private void evaluateWithdrawRisk(Long userId, BigDecimal amount, String clientIp) {
        RiskEvaluateDTO riskDto = new RiskEvaluateDTO();
        riskDto.setUserId(userId);
        riskDto.setBizType("WITHDRAW");
        riskDto.setAmount(amount);
        riskDto.setClientIp(clientIp);
        RiskEvaluateVO riskResult = riskEngineService.evaluate(riskDto);
        if (RiskDecisionEnum.BLOCK.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.FREEZE.name().equals(riskResult.getDecision())
                || RiskDecisionEnum.REVIEW.name().equals(riskResult.getDecision())) {
            throw new BizException(ResultCodeEnum.ACCOUNT_FROZEN, riskResult.getMessage());
        }
    }

    private LedgerCommand buildWithdrawLedgerCommand(Long userId, String orderNo, BigDecimal amount,
                                                     String idempotentKey, LedgerBizType bizType) {
        LedgerCommand cmd = new LedgerCommand();
        cmd.setIdempotentKey(idempotentKey);
        cmd.setUserId(userId);
        cmd.setAccountType(AccountType.FIAT);
        cmd.setCurrency("CNY");
        cmd.setBizType(bizType);
        cmd.setBizOrderNo(orderNo);
        cmd.setAmount(amount);
        cmd.setRemark("法币提现");
        return cmd;
    }

    private void writeWithdrawAudit(LedgerResult result) {
        try {
            ledgerAuditSupport.writeFromLedgerResult(result, "WITHDRAW", "PAYMENT", "");
        } catch (Exception ignored) {
            // audit is best-effort
        }
    }

    private void writeRechargeAudit(LedgerResult result) {
        try {
            ledgerAuditSupport.writeFromLedgerResult(result, "RECHARGE", "PAYMENT", "");
        } catch (Exception ignored) {
            // audit is best-effort
        }
    }

    private void savePaymentSuccessOutbox(RechargeOrder order, Long ledgerId) {
        try {
            String payload = objectMapper.writeValueAsString(java.util.Map.of(
                    "orderNo", order.getOrderNo(),
                    "userId", order.getUserId(),
                    "amount", order.getActualAmount(),
                    "ledgerId", ledgerId,
                    "channel", order.getChannel() != null ? order.getChannel() : ""));
            outboxService.save("recharge_order", order.getOrderNo(),
                    OutboxEventType.PAYMENT_SUCCESS, payload, order.getOrderNo());
        } catch (Exception ignored) {
            // outbox is best-effort for mock flow
        }
    }

    private DepositHistoryVO toDepositHistoryVO(RechargeOrder order) {
        String channel = order.getChannel();
        if (!StringUtils.hasText(channel) && order.getChannelId() != null) {
            PaymentChannel paymentChannel = paymentChannelMapper.selectById(order.getChannelId());
            channel = paymentChannel != null ? paymentChannel.getChannelCode() : null;
        }
        return DepositHistoryVO.builder()
                .orderNo(order.getOrderNo())
                .amount(order.getAmount())
                .channel(channel)
                .status(PaymentStatusMapper.toDepositStatus(order.getStatus()))
                .createdAt(order.getCreatedAt())
                .build();
    }

    private WithdrawHistoryVO toWithdrawHistoryVO(WithdrawOrder order) {
        return WithdrawHistoryVO.builder()
                .orderNo(order.getOrderNo())
                .amount(order.getAmount())
                .status(PaymentStatusMapper.toWithdrawStatus(order.getStatus()))
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Override
    public PageResult<ReconciliationVO> listReconciliation(ReconciliationQueryDTO query) {
        LambdaQueryWrapper<ReconciliationRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getChannelId() != null) {
            wrapper.eq(ReconciliationRecord::getChannelId, query.getChannelId());
        }
        if (query.getReconDate() != null) {
            wrapper.eq(ReconciliationRecord::getReconDate, query.getReconDate());
        }
        wrapper.orderByDesc(ReconciliationRecord::getReconDate);

        Page<ReconciliationRecord> page = reconciliationRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);

        List<ReconciliationVO> records = page.getRecords().stream()
                .map(this::toReconciliationVO)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    private void validateChannel(PaymentChannel channel) {
        if (channel == null) {
            throw new BizException(ResultCodeEnum.PAYMENT_CHANNEL_ERROR, "支付渠道不存在");
        }
        if (channel.getStatus() == null || channel.getStatus() != PaymentChannelStatus.ENABLED.getCode()) {
            throw new BizException(ResultCodeEnum.PAYMENT_CHANNEL_ERROR, "支付渠道已停用");
        }
        if (!"IN".equals(channel.getDirection()) && !"BOTH".equals(channel.getDirection())) {
            throw new BizException(ResultCodeEnum.PAYMENT_CHANNEL_ERROR, "渠道不支持充值");
        }
    }

    private void validateAmount(PaymentChannel channel, BigDecimal amount) {
        if (channel.getMinAmount() != null && amount.compareTo(channel.getMinAmount()) < 0) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "低于渠道最小充值金额");
        }
        if (channel.getMaxAmount() != null && amount.compareTo(channel.getMaxAmount()) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "超过渠道单笔限额");
        }
    }

    private void validateDailyLimit(PaymentChannel channel, Long userId, BigDecimal amount) {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        BigDecimal used = rechargeOrderMapper.sumSuccessAmountByChannelAndDate(
                channel.getId(), userId, start, end);
        if (used == null) {
            used = BigDecimal.ZERO;
        }
        BigDecimal dailyLimit = resolveDailyLimit(channel);
        if (used.add(amount).compareTo(dailyLimit) > 0) {
            throw new BizException(ResultCodeEnum.BET_LIMIT_EXCEEDED, "超过渠道每日限额");
        }
    }

    private BigDecimal resolveDailyLimit(PaymentChannel channel) {
        if (!StringUtils.hasText(channel.getConfigJson())) {
            return DEFAULT_DAILY_LIMIT;
        }
        try {
            var node = objectMapper.readTree(channel.getConfigJson());
            if (node.has("dailyLimit")) {
                return new BigDecimal(node.get("dailyLimit").asText());
            }
        } catch (Exception ignored) {
            // use default
        }
        return DEFAULT_DAILY_LIMIT;
    }

    private boolean verifySign(PaymentChannel channel, PaymentCallbackDTO request) {
        if (channel == null || channel.getApiKey() == null) {
            return false;
        }
        return PaymentSignUtil.verifyCallbackSign(
                channel.getApiKey(),
                request.getMerchantNo(),
                request.getOrderNo(),
                request.getThirdOrderNo(),
                request.getAmount(),
                request.getStatus(),
                request.getTimestamp(),
                request.getSign());
    }

    private PaymentCallbackLog buildCallbackLog(PaymentCallbackDTO request, PaymentChannel channel,
                                                String rawBody, String clientIp, boolean signValid) {
        PaymentCallbackLog log = new PaymentCallbackLog();
        log.setCallbackId(request.getThirdOrderNo());
        log.setOrderNo(request.getOrderNo());
        log.setChannelCode(channel != null ? channel.getChannelCode() : request.getMerchantNo());
        log.setCallbackType(CallbackType.RECHARGE.getCode());
        log.setRawBody(rawBody);
        log.setParsedAmount(PaymentAmountUtil.normalize(request.getAmount()));
        log.setSignValid(signValid ? 1 : 0);
        log.setProcessStatus(CallbackProcessStatus.PENDING.getCode());
        log.setClientIp(clientIp);
        log.setCreatedAt(LocalDateTime.now());
        return log;
    }

    private void markCallback(PaymentCallbackLog log, CallbackProcessStatus status, String errorMsg) {
        if (log == null || log.getId() == null) {
            return;
        }
        log.setProcessStatus(status.getCode());
        log.setErrorMsg(errorMsg);
        log.setProcessedAt(LocalDateTime.now());
        paymentCallbackLogMapper.updateById(log);
    }

    private void publishCallbackEvent(PaymentCallbackDTO request, PaymentChannel channel) {
        PaymentMessage message = new PaymentMessage();
        message.setEventType("CALLBACK_RECEIVED");
        message.setOrderNo(request.getOrderNo());
        message.setCallbackId(request.getThirdOrderNo());
        message.setChannelCode(channel != null ? channel.getChannelCode() : null);
        message.setAmount(request.getAmount());
        paymentMqProducer.publishCallback(message);
    }

    private void publishSuccessEvent(RechargeOrder order, PaymentChannel channel,
                                     String callbackId, Long ledgerId) {
        PaymentMessage message = new PaymentMessage();
        message.setEventType("RECHARGE_SUCCESS");
        message.setOrderNo(order.getOrderNo());
        message.setUserId(order.getUserId());
        message.setChannelId(channel.getId());
        message.setChannelCode(channel.getChannelCode());
        message.setAmount(order.getActualAmount());
        message.setCallbackId(callbackId);
        message.setLedgerId(ledgerId);
        message.setIdempotentKey("PAYMENT:CB:" + callbackId);
        paymentMqProducer.publishSuccess(message);
    }

    private void publishReconciliationEvent(RechargeOrder order, PaymentChannel channel) {
        PaymentMessage message = new PaymentMessage();
        message.setEventType("RECONCILIATION_TRIGGER");
        message.setOrderNo(order.getOrderNo());
        message.setChannelId(channel.getId());
        message.setChannelCode(channel.getChannelCode());
        message.setAmount(order.getActualAmount());
        paymentMqProducer.publishReconciliation(message);
    }

    private String buildMockPayUrl(PaymentChannel channel, String orderNo, String channelOrderNo,
                                   java.math.BigDecimal amount) {
        String baseUrl = paymentProperties.getMockPayBaseUrl();
        if (!StringUtils.hasText(baseUrl)) {
            baseUrl = "http://127.0.0.1:3000/pay/mock";
        }
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + "orderNo=" + orderNo
                + "&amount=" + amount.stripTrailingZeros().toPlainString()
                + "&channel=" + channel.getChannelCode()
                + "&channelOrderNo=" + channelOrderNo;
    }

    private String toRawBody(PaymentCallbackDTO request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return request.toString();
        }
    }

    private PaymentCallbackVO successResponse() {
        return PaymentCallbackVO.builder().code("SUCCESS").message("success").build();
    }

    private PaymentChannelVO toChannelVO(PaymentChannel channel) {
        return PaymentChannelVO.builder()
                .channelId(channel.getId())
                .channelCode(channel.getChannelCode())
                .channelName(resolveChannelName(channel))
                .channelType(channel.getChannelType())
                .feeRate(channel.getFeeRate())
                .minAmount(channel.getMinAmount())
                .maxAmount(channel.getMaxAmount())
                .settlementType(channel.getSettlementType())
                .build();
    }

    private String resolveChannelName(PaymentChannel channel) {
        String storedName = channel.getChannelName();
        if (StringUtils.hasText(storedName) && !looksLikeMojibake(storedName)) {
            return storedName;
        }
        PaymentChannelType type = PaymentChannelType.fromCode(channel.getChannelType());
        if (type == null) {
            type = PaymentChannelType.fromCode(channel.getChannelCode());
        }
        if (type != null) {
            return type.getDesc();
        }
        return StringUtils.hasText(storedName) ? storedName : channel.getChannelCode();
    }

    private boolean looksLikeMojibake(String text) {
        return text.contains("æ") || text.contains("ç") || text.contains("Ã") || text.contains("â");
    }

    private RechargeOrderVO toOrderVO(RechargeOrder order, PaymentChannel channel) {
        RechargeOrderStatus status = RechargeOrderStatus.fromCode(order.getStatus());
        return RechargeOrderVO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .channelCode(channel != null ? channel.getChannelCode() : null)
                .channelName(channel != null ? resolveChannelName(channel) : null)
                .amount(order.getAmount())
                .actualAmount(order.getActualAmount())
                .fee(order.getFee())
                .currency(order.getCurrency())
                .status(order.getStatus())
                .statusDesc(status.getDesc())
                .channelOrderNo(order.getChannelOrderNo())
                .payUrl(order.getPayUrl())
                .expireAt(order.getExpireAt())
                .paidAt(order.getPaidAt())
                .ledgerId(order.getLedgerId())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private ReconciliationVO toReconciliationVO(ReconciliationRecord record) {
        ReconciliationStatus status = ReconciliationStatus.fromCode(record.getStatus());
        PaymentChannel channel = paymentChannelMapper.selectById(record.getChannelId());
        return ReconciliationVO.builder()
                .reconNo(record.getReconNo())
                .channelId(record.getChannelId())
                .channelCode(channel != null ? channel.getChannelCode() : null)
                .reconDate(record.getReconDate())
                .channelTotalAmount(record.getChannelTotalAmount())
                .platformTotalAmount(record.getPlatformTotalAmount())
                .diffAmount(record.getDiffAmount())
                .channelTotalCount(record.getChannelTotalCount())
                .platformTotalCount(record.getPlatformTotalCount())
                .diffCount(record.getDiffCount())
                .status(record.getStatus())
                .statusDesc(status.getDesc())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
