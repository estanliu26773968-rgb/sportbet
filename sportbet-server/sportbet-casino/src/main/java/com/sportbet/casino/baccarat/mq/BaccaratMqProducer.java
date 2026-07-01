package com.sportbet.casino.baccarat.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class BaccaratMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public BaccaratMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishBet(BaccaratMessage message) {
        publish(BaccaratMqConstants.ROUTING_BET, message);
    }

    public void publishSettlement(BaccaratMessage message) {
        publish(BaccaratMqConstants.ROUTING_SETTLEMENT, message);
    }

    private void publish(String routingKey, BaccaratMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(BaccaratMqConstants.EXCHANGE_BACCARAT, routingKey, message);
    }
}
