package com.sportbet.wallet.mq;

import com.rabbitmq.client.Channel;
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
public class WalletCompensateConsumer {

    private final LedgerService ledgerService;
    private final WalletMessageConverter messageConverter;

    public WalletCompensateConsumer(LedgerService ledgerService, WalletMessageConverter messageConverter) {
        this.ledgerService = ledgerService;
        this.messageConverter = messageConverter;
    }

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_COMPENSATE)
    public void onMessage(WalletLedgerMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            LedgerCommand command = messageConverter.toCommand(message);
            String op = message.getOperation() == null ? "REFUND" : message.getOperation();
            if ("SETTLE".equals(op)) {
                ledgerService.settle(command);
            } else if ("UNFREEZE".equals(op)) {
                ledgerService.unfreeze(command);
            } else {
                ledgerService.refund(command);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("wallet.compensate consume failed, messageId={}", message.getMessageId(), ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
