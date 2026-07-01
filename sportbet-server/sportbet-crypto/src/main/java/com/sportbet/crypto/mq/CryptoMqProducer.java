package com.sportbet.crypto.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class CryptoMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public CryptoMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishRecharge(CryptoMessage message) {
        publish(CryptoMqConstants.ROUTING_RECHARGE, message);
    }

    public void publishWithdraw(CryptoMessage message) {
        publish(CryptoMqConstants.ROUTING_WITHDRAW, message);
    }

    public void publishConfirmation(CryptoMessage message) {
        publish(CryptoMqConstants.ROUTING_CONFIRMATION, message);
    }

    public void publishCompensate(CryptoMessage message) {
        publish(CryptoMqConstants.ROUTING_COMPENSATE, message);
    }

    private void publish(String routingKey, CryptoMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(CryptoMqConstants.EXCHANGE_CRYPTO, routingKey, message);
    }
}
