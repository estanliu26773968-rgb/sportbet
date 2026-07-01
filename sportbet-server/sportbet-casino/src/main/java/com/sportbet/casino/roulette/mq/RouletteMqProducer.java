package com.sportbet.casino.roulette.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RouletteMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public RouletteMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishSpinCreated(RouletteMessage message) {
        message.setEventType("SPIN_CREATED");
        publish(RouletteMqConstants.ROUTING_SPIN_CREATED, message);
    }

    public void publishSpinSettled(RouletteMessage message) {
        message.setEventType("SPIN_SETTLED");
        publish(RouletteMqConstants.ROUTING_SPIN_SETTLED, message);
    }

    private void publish(String routingKey, RouletteMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(RouletteMqConstants.EXCHANGE_ROULETTE, routingKey, message);
    }
}
