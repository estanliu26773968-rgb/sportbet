package com.sportbet.sportsbook.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SportsbookMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public SportsbookMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishBet(SportsbookMessage message) {
        publish(SportsbookMqConstants.ROUTING_BET, message);
    }

    public void publishResult(SportsbookMessage message) {
        publish(SportsbookMqConstants.ROUTING_RESULT, message);
    }

    public void publishSettlement(SportsbookMessage message) {
        publish(SportsbookMqConstants.ROUTING_SETTLEMENT, message);
    }

    public void publishCompensate(SportsbookMessage message) {
        publish(SportsbookMqConstants.ROUTING_COMPENSATE, message);
    }

    private void publish(String routingKey, SportsbookMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(SportsbookMqConstants.EXCHANGE_SPORTSBOOK, routingKey, message);
    }
}
