package com.sportbet.casino.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class CasinoMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public CasinoMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishBet(CasinoMessage message) {
        publish(CasinoMqConstants.ROUTING_BET, message);
    }

    public void publishResult(CasinoMessage message) {
        publish(CasinoMqConstants.ROUTING_RESULT, message);
    }

    public void publishSettlement(CasinoMessage message) {
        publish(CasinoMqConstants.ROUTING_SETTLEMENT, message);
    }

    public void publishCompensate(CasinoMessage message) {
        publish(CasinoMqConstants.ROUTING_COMPENSATE, message);
    }

    private void publish(String routingKey, CasinoMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(CasinoMqConstants.EXCHANGE_CASINO, routingKey, message);
    }
}
