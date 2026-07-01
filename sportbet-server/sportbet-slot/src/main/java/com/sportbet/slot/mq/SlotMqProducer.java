package com.sportbet.slot.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SlotMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public SlotMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishSpin(SlotMessage message) {
        publish(SlotMqConstants.ROUTING_SPIN, message);
    }

    public void publishResult(SlotMessage message) {
        publish(SlotMqConstants.ROUTING_RESULT, message);
    }

    public void publishSettlement(SlotMessage message) {
        publish(SlotMqConstants.ROUTING_SETTLEMENT, message);
    }

    public void publishCompensate(SlotMessage message) {
        publish(SlotMqConstants.ROUTING_COMPENSATE, message);
    }

    private void publish(String routingKey, SlotMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(SlotMqConstants.EXCHANGE_SLOT, routingKey, message);
    }
}
