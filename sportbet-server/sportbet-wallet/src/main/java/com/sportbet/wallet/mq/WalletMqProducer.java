package com.sportbet.wallet.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class WalletMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public WalletMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishFreeze(WalletLedgerMessage message) {
        publish(WalletMqConstants.ROUTING_FREEZE, message);
    }

    public void publishLedger(WalletLedgerMessage message) {
        publish(WalletMqConstants.ROUTING_LEDGER, message);
    }

    public void publishSettlement(WalletLedgerMessage message) {
        publish(WalletMqConstants.ROUTING_SETTLEMENT, message);
    }

    public void publishConfirmed(WalletConfirmedMessage message) {
        publish(WalletMqConstants.ROUTING_CONFIRMED, message);
    }

    private void publish(String routingKey, Object message) {
        if (message instanceof WalletLedgerMessage ledgerMsg && ledgerMsg.getMessageId() == null) {
            ledgerMsg.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        if (message instanceof WalletConfirmedMessage confirmMsg && confirmMsg.getMessageId() == null) {
            confirmMsg.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(WalletMqConstants.EXCHANGE_WALLET, routingKey, message);
    }
}
