package com.sportbet.slot.reel.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import static com.sportbet.slot.mq.SlotMqConstants.EXCHANGE_SLOT;

@Component
public class ReelSlotMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public ReelSlotMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishSpinCreated(ReelSlotMessage message) {
        if (message.getOrderNo() == null) {
            throw new IllegalArgumentException("orderNo required");
        }
        rabbitTemplate.convertAndSend(EXCHANGE_SLOT, ReelSlotMqConstants.ROUTING_SLOT_SPIN_CREATED, message);
    }
}
