package com.sportbet.lottery.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.outbox.domain.enums.OutboxEventType;
import com.sportbet.outbox.service.OutboxService;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.mq.WalletLedgerMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class LotteryOutboxService {

    private static final String AGGREGATE_TYPE = "lottery_order";

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public LotteryOutboxService(OutboxService outboxService, ObjectMapper objectMapper) {
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    public void saveWalletFreeze(String orderNo, Long orderId, Long userId, BigDecimal amount, String traceId) {
        try {
            WalletLedgerMessage msg = new WalletLedgerMessage();
            msg.setOperation("FREEZE");
            msg.setIdempotentKey("LOTTERY:FREEZE:" + orderNo);
            msg.setUserId(userId);
            msg.setAccountType(AccountType.FIAT);
            msg.setCurrency("CNY");
            msg.setBizType(LedgerBizType.LOTTERY_BET);
            msg.setBizOrderNo(orderNo);
            msg.setAmount(amount);
            Map<String, Object> meta = new HashMap<>();
            meta.put("orderId", orderId);
            meta.put("traceId", traceId);
            msg.setRemark(objectMapper.writeValueAsString(meta));
            outboxService.save(AGGREGATE_TYPE, orderNo, OutboxEventType.WALLET_FREEZE,
                    objectMapper.writeValueAsString(msg), traceId);
        } catch (Exception ex) {
            throw new BizException(ResultCodeEnum.SYSTEM_BUSY, "资金冻结事件写入失败");
        }
    }
}
