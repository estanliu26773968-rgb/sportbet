package com.sportbet.wallet.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.support.FundAuditTraceService;
import com.sportbet.wallet.support.LedgerAuditSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;

@Slf4j
@Component
public class WalletFreezeConsumer {

    private final LedgerService ledgerService;
    private final WalletMessageConverter messageConverter;
    private final MqIdempotentService idempotentService;
    private final LedgerAuditSupport ledgerAuditSupport;
    private final FundAuditTraceService fundAuditTraceService;
    private final WalletMqProducer walletMqProducer;
    private final ObjectMapper objectMapper;
    private final RiskExposureService riskExposureService;

    public WalletFreezeConsumer(LedgerService ledgerService, WalletMessageConverter messageConverter,
                                MqIdempotentService idempotentService, LedgerAuditSupport ledgerAuditSupport,
                                FundAuditTraceService fundAuditTraceService, WalletMqProducer walletMqProducer,
                                ObjectMapper objectMapper, RiskExposureService riskExposureService) {
        this.ledgerService = ledgerService;
        this.messageConverter = messageConverter;
        this.idempotentService = idempotentService;
        this.ledgerAuditSupport = ledgerAuditSupport;
        this.fundAuditTraceService = fundAuditTraceService;
        this.walletMqProducer = walletMqProducer;
        this.objectMapper = objectMapper;
        this.riskExposureService = riskExposureService;
    }

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_FREEZE)
    public void onMessage(WalletLedgerMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getBizOrderNo();
        if (!idempotentService.tryConsume(msgId, WalletMqConstants.QUEUE_WALLET_FREEZE, "wallet-freeze")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        WalletConfirmedMessage confirm = new WalletConfirmedMessage();
        confirm.setOrderNo(message.getBizOrderNo());
        confirm.setUserId(message.getUserId());
        confirm.setOperation(message.getOperation());
        confirm.setBizType(message.getBizType() != null ? message.getBizType().name() : "");
        confirm.setAmount(message.getAmount());
        confirm.setTraceId(extractTraceId(message));
        boolean walletFrozen = false;
        try {
            LedgerCommand command = messageConverter.toCommand(message);
            LedgerResult result;
            if ("UNFREEZE".equals(message.getOperation())) {
                result = ledgerService.unfreeze(command);
            } else {
                result = ledgerService.freeze(command);
                walletFrozen = true;
            }
            try {
                String changeType = message.getBizType() != null ? message.getBizType().name() : "SPORT_BET";
                String sourceModule = changeType.startsWith("LOTTERY") ? "LOTTERY"
                        : changeType.startsWith("CASINO") || changeType.startsWith("SLOT") ? "CASINO" : "SPORTSBOOK";
                ledgerAuditSupport.writeFromLedgerResult(result, changeType, sourceModule, "");
            } catch (Exception auditEx) {
                log.warn("account_change_log write skipped, orderNo={}: {}", message.getBizOrderNo(), auditEx.getMessage());
            }
            BigDecimal afterBal = result.getAvailableBalance() != null ? result.getAvailableBalance() : BigDecimal.ZERO;
            BigDecimal beforeBal = afterBal.add(message.getAmount() != null ? message.getAmount() : BigDecimal.ZERO);
            try {
                String bizTag = message.getBizType() != null ? message.getBizType().name() : "SPORT_BET";
                fundAuditTraceService.append(confirm.getTraceId(), message.getUserId(), message.getBizOrderNo(),
                        bizTag, "WALLET_FREEZE", "wallet_ledger", result.getLedgerId(),
                        result.getLedgerNo(), message.getAmount(), beforeBal, afterBal, message.getRemark());
            } catch (Exception traceEx) {
                log.warn("fund_audit_trace write skipped, orderNo={}: {}", message.getBizOrderNo(), traceEx.getMessage());
            }
            confirm.setSuccess(true);
            confirm.setLedgerId(result.getLedgerId());
            confirm.setBetOrderId(extractBetOrderId(message));
            if (isSportExposureOrder(message)) {
                try {
                    riskExposureService.commitExposure(message.getBizOrderNo());
                } catch (Exception commitEx) {
                    log.error("commit exposure failed after wallet freeze, orderNo={}", message.getBizOrderNo(), commitEx);
                }
            }
            walletMqProducer.publishConfirmed(confirm);
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("wallet.freeze consume failed, messageId={}", msgId, ex);
            idempotentService.markFailed(msgId, WalletMqConstants.QUEUE_WALLET_FREEZE, ex.getMessage());
            if (isSportExposureOrder(message) && !walletFrozen) {
                try {
                    riskExposureService.releaseExposureByOrderNo(message.getBizOrderNo(), "FREEZE_FAILED");
                } catch (Exception releaseEx) {
                    log.warn("release exposure failed, orderNo={}", message.getBizOrderNo(), releaseEx);
                }
            }
            confirm.setSuccess(false);
            confirm.setErrorMsg(ex.getMessage());
            walletMqProducer.publishConfirmed(confirm);
            channel.basicNack(deliveryTag, false, false);
        }
    }

    private String extractTraceId(WalletLedgerMessage message) {
        try {
            if (message.getRemark() != null && message.getRemark().startsWith("{")) {
                JsonNode node = objectMapper.readTree(message.getRemark());
                if (node.has("traceId")) return node.get("traceId").asText();
            }
        } catch (Exception ignored) {
        }
        return message.getBizOrderNo();
    }

    private Long extractBetOrderId(WalletLedgerMessage message) {
        try {
            if (message.getRemark() != null && message.getRemark().startsWith("{")) {
                JsonNode node = objectMapper.readTree(message.getRemark());
                if (node.has("betOrderId")) return node.get("betOrderId").asLong();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private boolean isSportExposureOrder(WalletLedgerMessage message) {
        if (message == null || !"FREEZE".equals(message.getOperation())) {
            return false;
        }
        String orderNo = message.getBizOrderNo();
        return orderNo != null && (orderNo.startsWith("BO") || orderNo.startsWith("PL"));
    }
}
