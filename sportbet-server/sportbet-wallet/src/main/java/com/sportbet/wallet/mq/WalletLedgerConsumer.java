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
public class WalletLedgerConsumer {

    private final LedgerService ledgerService;
    private final WalletMessageConverter messageConverter;

    public WalletLedgerConsumer(LedgerService ledgerService, WalletMessageConverter messageConverter) {
        this.ledgerService = ledgerService;
        this.messageConverter = messageConverter;
    }

    @RabbitListener(queues = WalletMqConstants.QUEUE_WALLET_LEDGER)
    public void onMessage(WalletLedgerMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            LedgerCommand command = messageConverter.toCommand(message);
            String op = message.getOperation() == null ? "RECHARGE" : message.getOperation();
            dispatch(op, command);
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("wallet.ledger consume failed, messageId={}", message.getMessageId(), ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }

    private void dispatch(String operation, LedgerCommand command) {
        switch (operation) {
            case "RECHARGE", "USDT_RECHARGE" -> ledgerService.recharge(command);
            case "WITHDRAW", "USDT_WITHDRAW" -> ledgerService.withdraw(command);
            default -> ledgerService.recharge(command);
        }
    }
}
