package com.sportbet.casino.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class CasinoOutboxService {

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public CasinoOutboxService(OutboxService outboxService, ObjectMapper objectMapper) {
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    public void saveWalletFreeze(String aggregateType, String orderNo, Long orderId, Long userId,
                                 BigDecimal amount, String idempotentPrefix, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("FREEZE");
            msg.setIdempotentKey(idempotentPrefix + ":FREEZE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.CASINO_BET);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(amount);
            Map<String, Object> meta = new HashMap<>();
            meta.put("orderId", orderId);
            meta.put("traceId", traceId);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save(aggregateType, orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "资金冻结事件写入失败");
        }
    }

    public void saveWalletSettle(String aggregateType, String orderNo, Long orderId, Long userId,
                                 BigDecimal betAmount, BigDecimal winAmount, SettleType settleType,
                                 String idempotentPrefix, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("SETTLE");
            msg.setIdempotentKey(idempotentPrefix + ":SETTLE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.CASINO_SETTLE);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(betAmount);
            msg.setWinAmount(winAmount);
            msg.setSettleType(settleType);
            Map<String, Object> meta = new HashMap<>();
            meta.put("orderId", orderId);
            meta.put("settleType", settleType.name());
            meta.put("traceId", traceId);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save(aggregateType, orderNo, OutboxEventType.WALLET_SETTLE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "资金结算事件写入失败");
        }
    }
}
