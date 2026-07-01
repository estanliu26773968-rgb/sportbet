package com.sportbet.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.domain.dto.RechargeCreateDTO;
import com.sportbet.payment.domain.entity.PaymentCallbackLog;
import com.sportbet.payment.domain.entity.PaymentChannel;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.enums.CallbackProcessStatus;
import com.sportbet.payment.domain.enums.RechargeOrderStatus;
import com.sportbet.payment.domain.vo.RechargeCreateVO;
import com.sportbet.payment.mapper.PaymentCallbackLogMapper;
import com.sportbet.payment.mapper.PaymentChannelMapper;
import com.sportbet.payment.mapper.RechargeOrderMapper;
import com.sportbet.payment.mapper.ReconciliationRecordMapper;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.payment.properties.PaymentProperties;
import com.sportbet.payment.mq.PaymentMqProducer;
import com.sportbet.payment.service.PaymentIdempotentService;
import com.sportbet.payment.service.impl.PaymentServiceImpl;
import com.sportbet.payment.util.PaymentSignUtil;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.risk.service.RiskEngineService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.support.LedgerAuditSupport;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceTest {

    @Mock
    private RechargeOrderMapper rechargeOrderMapper;
    @Mock
    private WithdrawOrderMapper withdrawOrderMapper;
    @Mock
    private PaymentChannelMapper paymentChannelMapper;
    @Mock
    private PaymentCallbackLogMapper paymentCallbackLogMapper;
    @Mock
    private ReconciliationRecordMapper reconciliationRecordMapper;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private WalletAccountService walletAccountService;
    @Mock
    private LedgerAuditSupport ledgerAuditSupport;
    @Mock
    private RiskEngineService riskEngineService;
    @Mock
    private OutboxService outboxService;
    @Mock
    private PaymentIdempotentService idempotentService;
    @Mock
    private PaymentMqProducer paymentMqProducer;
    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private PaymentChannel alipayChannel;
    private RechargeOrder pendingOrder;

    @BeforeEach
    void setUp() {
        PaymentProperties paymentProperties = new PaymentProperties();
        paymentProperties.setMockPayBaseUrl("http://localhost:5173/pay/mock");
        paymentService = new PaymentServiceImpl(
                rechargeOrderMapper, withdrawOrderMapper, paymentChannelMapper, paymentCallbackLogMapper,
                reconciliationRecordMapper, ledgerService, walletAccountService, ledgerAuditSupport,
                riskEngineService, outboxService, idempotentService,
                paymentMqProducer, snowflakeIdGenerator, objectMapper, paymentProperties);

        alipayChannel = new PaymentChannel();
        alipayChannel.setId(10002L);
        alipayChannel.setChannelCode("ALIPAY");
        alipayChannel.setChannelName("支付宝");
        alipayChannel.setChannelType("ALIPAY");
        alipayChannel.setDirection("IN");
        alipayChannel.setMerchantId("MCH_ALIPAY");
        alipayChannel.setApiKey("sportbet-alipay-secret-key");
        alipayChannel.setFeeRate(new BigDecimal("0.0060"));
        alipayChannel.setMinAmount(new BigDecimal("10.0000"));
        alipayChannel.setMaxAmount(new BigDecimal("50000.0000"));
        alipayChannel.setStatus(1);
        alipayChannel.setConfigJson("{\"dailyLimit\":\"100000.0000\"}");

        pendingOrder = new RechargeOrder();
        pendingOrder.setId(1L);
        pendingOrder.setOrderNo("RO20260001");
        pendingOrder.setUserId(2001L);
        pendingOrder.setChannelId(10002L);
        pendingOrder.setAmount(new BigDecimal("100.0000"));
        pendingOrder.setFee(new BigDecimal("0.6000"));
        pendingOrder.setCurrency("CNY");
        pendingOrder.setStatus(RechargeOrderStatus.PENDING.getCode());
        pendingOrder.setExpireAt(LocalDateTime.now().plusMinutes(30));
    }

    @Test
    void createRecharge_success() {
        RechargeCreateDTO request = new RechargeCreateDTO();
        request.setChannelCode("ALIPAY");
        request.setAmount(new BigDecimal("100.0000"));

        when(idempotentService.getCachedRecharge(2001L, null)).thenReturn(null);
        when(paymentChannelMapper.selectByChannelCode("ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.sumSuccessAmountByChannelAndDate(any(), any(), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(snowflakeIdGenerator.nextId()).thenReturn(20260001L, 20260002L);
        doAnswer(inv -> {
            RechargeOrder order = inv.getArgument(0);
            order.setId(10L);
            return 1;
        }).when(rechargeOrderMapper).insert(any(RechargeOrder.class));

        RechargeCreateVO result = paymentService.createRecharge(2001L, "127.0.0.1", request);

        assertNotNull(result.getOrderNo());
        assertNotNull(result.getPayUrl());
        verify(rechargeOrderMapper).insert(any(RechargeOrder.class));
    }

    @Test
    void createRecharge_duplicateIdempotent() {
        RechargeCreateDTO request = new RechargeCreateDTO();
        request.setChannelCode("ALIPAY");
        request.setAmount(new BigDecimal("100.0000"));
        request.setIdempotentKey("IDEM-001");

        RechargeCreateVO cached = RechargeCreateVO.builder()
                .orderNo("RO-CACHED").payUrl("http://cached").build();
        when(idempotentService.getCachedRecharge(2001L, "IDEM-001")).thenReturn(cached);

        RechargeCreateVO result = paymentService.createRecharge(2001L, "127.0.0.1", request);

        assertEquals("RO-CACHED", result.getOrderNo());
        verify(rechargeOrderMapper, never()).insert(any());
    }

    @Test
    void handleCallback_success() {
        PaymentCallbackDTO callback = buildCallback("SUCCESS");
        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));
        when(ledgerService.recharge(any(LedgerCommand.class))).thenReturn(LedgerResult.builder()
                .success(true).ledgerId(5001L).ledgerNo("LG5001").build());

        var result = paymentService.handleCallback(callback, "10.0.0.1");

        assertEquals("SUCCESS", result.getCode());
        ArgumentCaptor<LedgerCommand> ledgerCaptor = ArgumentCaptor.forClass(LedgerCommand.class);
        verify(ledgerService).recharge(ledgerCaptor.capture());
        assertEquals(0, new BigDecimal("100.0000").compareTo(ledgerCaptor.getValue().getAmount()));
        ArgumentCaptor<RechargeOrder> captor = ArgumentCaptor.forClass(RechargeOrder.class);
        verify(rechargeOrderMapper).updateById(captor.capture());
        assertEquals(RechargeOrderStatus.SUCCESS.getCode(), captor.getValue().getStatus());
        assertEquals(5001L, captor.getValue().getLedgerId());
        verify(paymentMqProducer).publishSuccess(any());
    }

    @Test
    void handleCallback_duplicateWhenOrderAlreadySuccess() {
        pendingOrder.setStatus(RechargeOrderStatus.SUCCESS.getCode());
        PaymentCallbackDTO callback = buildCallback("SUCCESS");

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        var result = paymentService.handleCallback(callback, "10.0.0.1");

        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void handleCallback_amountMismatch() {
        PaymentCallbackDTO callback = buildCallback("SUCCESS");
        callback.setAmount(new BigDecimal("200.0000"));
        String content = PaymentSignUtil.buildSignContent(
                callback.getMerchantNo(), callback.getOrderNo(), callback.getThirdOrderNo(),
                callback.getAmount(), callback.getStatus(), callback.getTimestamp());
        callback.setSign(PaymentSignUtil.sign("sportbet-alipay-secret-key", content));

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.handleCallback(callback, "10.0.0.1"));
        assertEquals(ResultCodeEnum.PARAM_ERROR.getCode(), ex.getCode());
        verify(ledgerService, never()).recharge(any());
    }

    @Test
    void handleCallback_signError() {
        PaymentCallbackDTO callback = buildCallback("SUCCESS");
        callback.setSign("invalid-sign");

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.handleCallback(callback, "10.0.0.1"));
        assertEquals(ResultCodeEnum.SIGN_VERIFY_FAILED.getCode(), ex.getCode());
    }

    @Test
    void handleCallback_orderNotFound() {
        PaymentCallbackDTO callback = buildCallback("SUCCESS");

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(null);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.handleCallback(callback, "10.0.0.1"));
        assertEquals(ResultCodeEnum.ORDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void handleCallback_ledgerFailThrows() {
        PaymentCallbackDTO callback = buildCallback("SUCCESS");

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));
        doThrow(new BizException(ResultCodeEnum.SYSTEM_BUSY))
                .when(ledgerService).recharge(any(LedgerCommand.class));

        assertThrows(BizException.class, () -> paymentService.handleCallback(callback, "10.0.0.1"));
        verify(rechargeOrderMapper, never()).updateById(any());
    }

    @Test
    void getOrder_success() {
        when(rechargeOrderMapper.selectByOrderNo("RO20260001")).thenReturn(pendingOrder);
        when(paymentChannelMapper.selectById(10002L)).thenReturn(alipayChannel);

        var vo = paymentService.getOrder("RO20260001", 2001L);
        assertEquals("RO20260001", vo.getOrderNo());
        assertEquals("ALIPAY", vo.getChannelCode());
    }

    @Test
    void getOrder_forbiddenWhenUserMismatch() {
        when(rechargeOrderMapper.selectByOrderNo("RO20260001")).thenReturn(pendingOrder);

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.getOrder("RO20260001", 9999L));
        assertEquals(ResultCodeEnum.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void listChannels_success() {
        when(paymentChannelMapper.selectEnabledInboundChannels()).thenReturn(java.util.List.of(alipayChannel));
        var channels = paymentService.listChannels();
        assertEquals(1, channels.size());
        assertEquals("ALIPAY", channels.get(0).getChannelCode());
    }

    @Test
    void handleCallback_paymentFailStatus() {
        PaymentCallbackDTO callback = buildCallback("FAIL");
        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        var result = paymentService.handleCallback(callback, "10.0.0.1");
        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
        ArgumentCaptor<RechargeOrder> captor = ArgumentCaptor.forClass(RechargeOrder.class);
        verify(rechargeOrderMapper).updateById(captor.capture());
        assertEquals(RechargeOrderStatus.FAIL.getCode(), captor.getValue().getStatus());
    }

    @Test
    void handleCallback_orderTimeout() {
        pendingOrder.setExpireAt(LocalDateTime.now().minusMinutes(1));
        PaymentCallbackDTO callback = buildCallback("SUCCESS");

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(null);
        when(paymentChannelMapper.selectByMerchantId("MCH_ALIPAY")).thenReturn(alipayChannel);
        when(rechargeOrderMapper.selectByOrderNoForUpdate("RO20260001")).thenReturn(pendingOrder);
        doAnswer(inv -> {
            PaymentCallbackLog log = inv.getArgument(0);
            log.setId(99L);
            return 1;
        }).when(paymentCallbackLogMapper).insert(any(PaymentCallbackLog.class));

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.handleCallback(callback, "10.0.0.1"));
        assertEquals(ResultCodeEnum.ORDER_STATUS_ERROR.getCode(), ex.getCode());
    }

    @Test
    void createRecharge_channelDisabled() {
        alipayChannel.setStatus(0);
        RechargeCreateDTO request = new RechargeCreateDTO();
        request.setChannelCode("ALIPAY");
        request.setAmount(new BigDecimal("100.0000"));

        when(paymentChannelMapper.selectByChannelCode("ALIPAY")).thenReturn(alipayChannel);

        BizException ex = assertThrows(BizException.class,
                () -> paymentService.createRecharge(2001L, "127.0.0.1", request));
        assertEquals(ResultCodeEnum.PAYMENT_CHANNEL_ERROR.getCode(), ex.getCode());
    }

    @Test
    void handleCallback_existingProcessedCallback() {
        PaymentCallbackLog existing = new PaymentCallbackLog();
        existing.setCallbackId("THIRD-001");
        existing.setProcessStatus(CallbackProcessStatus.PROCESSED.getCode());

        when(paymentCallbackLogMapper.selectByCallbackId("THIRD-001")).thenReturn(existing);

        var result = paymentService.handleCallback(buildCallback("SUCCESS"), "10.0.0.1");
        assertEquals("SUCCESS", result.getCode());
        verify(ledgerService, never()).recharge(any());
    }

    private PaymentCallbackDTO buildCallback(String status) {
        PaymentCallbackDTO dto = new PaymentCallbackDTO();
        dto.setMerchantNo("MCH_ALIPAY");
        dto.setOrderNo("RO20260001");
        dto.setThirdOrderNo("THIRD-001");
        dto.setAmount(new BigDecimal("100.0000"));
        dto.setStatus(status);
        dto.setTimestamp("1718000000");
        String content = PaymentSignUtil.buildSignContent(
                dto.getMerchantNo(), dto.getOrderNo(), dto.getThirdOrderNo(),
                dto.getAmount(), dto.getStatus(), dto.getTimestamp());
        dto.setSign(PaymentSignUtil.sign("sportbet-alipay-secret-key", content));
        return dto;
    }
}
