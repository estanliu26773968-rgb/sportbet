package com.sportbet.casino.blackjack.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class BlackjackMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public BlackjackMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishGameCreated(BlackjackMessage message) {
        message.setEventType("GAME_CREATED");
        publish(BlackjackMqConstants.ROUTING_GAME_CREATED, message);
    }

    public void publishGameSettled(BlackjackMessage message) {
        message.setEventType("GAME_SETTLED");
        publish(BlackjackMqConstants.ROUTING_GAME_SETTLED, message);
    }

    private void publish(String routingKey, BlackjackMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(BlackjackMqConstants.EXCHANGE_BLACKJACK, routingKey, message);
    }
}
