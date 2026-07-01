package com.sportbet.wallet.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.service.LedgerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class WalletSettlementConsumer {

    private final LedgerService ledgerService;
    private final WalletMessageConverter messageConverter;

    public WalletSettlementConsumer(LedgerService ledgerService, WalletMessageConverter messageConverter) {
        this.ledgerService = ledgerService;
        this.messageConverter = messageConverter;
    }

    private static final int MAX_ATTEMPTS = 10;

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_SETTLEMENT)
    public void onMessage(WalletLedgerMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getBizOrderNo();
        LedgerCommand command = messageConverter.toCommand(message);
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                ledgerService.settle(command);
                channel.basicAck(deliveryTag, false);
                return;
            } catch (BizException ex) {
                if (isRetryable(ex) && attempt < MAX_ATTEMPTS) {
                    log.warn("wallet.settlement retry {}/{}, messageId={}, code={}",
                            attempt, MAX_ATTEMPTS, msgId, ex.getCode());
                    sleepBackoff(attempt);
                    continue;
                }
                log.error("wallet.settlement consume failed, messageId={}", msgId, ex);
                channel.basicNack(deliveryTag, false, false);
                return;
            } catch (Exception ex) {
                log.error("wallet.settlement consume failed, messageId={}", msgId, ex);
                channel.basicNack(deliveryTag, false, false);
                return;
            }
        }
        channel.basicNack(deliveryTag, false, false);
    }

    private boolean isRetryable(BizException ex) {
        return ex.getCode() == ResultCodeEnum.SYSTEM_BUSY.getCode()
                || ex.getCode() == ResultCodeEnum.DUPLICATE_OPERATION.getCode();
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(400L * attempt);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
