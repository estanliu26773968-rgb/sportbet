package com.sportbet.casino.dragontiger.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class DragonTigerMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public DragonTigerMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishRoundCreated(DragonTigerMessage message) {
        message.setEventType("ROUND_CREATED");
        publish(DragonTigerMqConstants.ROUTING_ROUND_CREATED, message);
    }

    public void publishRoundSettled(DragonTigerMessage message) {
        message.setEventType("ROUND_SETTLED");
        publish(DragonTigerMqConstants.ROUTING_ROUND_SETTLED, message);
    }

    private void publish(String routingKey, DragonTigerMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(DragonTigerMqConstants.EXCHANGE_DRAGON_TIGER, routingKey, message);
    }
}
