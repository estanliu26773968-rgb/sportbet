package com.sportbet.sportsbook.parlay.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.sportsbook.mq.SportsbookMqConstants;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class ParlayMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public ParlayMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishParlayBetPlaced(ParlayMessage message) {
        message.setEventType("ParlayBetPlaced");
        message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        rabbitTemplate.convertAndSend(
                SportsbookMqConstants.EXCHANGE_SPORTSBOOK,
                ParlayMqConstants.ROUTING_PARLAY_BET_PLACED,
                message);
    }

    public void publishParlaySettled(ParlayMessage message) {
        message.setEventType("ParlaySettled");
        message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        rabbitTemplate.convertAndSend(
                SportsbookMqConstants.EXCHANGE_SPORTSBOOK,
                ParlayMqConstants.ROUTING_PARLAY_SETTLEMENT,
                message);
    }
}
