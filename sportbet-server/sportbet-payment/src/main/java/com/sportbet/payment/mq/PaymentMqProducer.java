package com.sportbet.payment.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentMqProducer {

    private final RabbitTemplate rabbitTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public PaymentMqProducer(RabbitTemplate rabbitTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.rabbitTemplate = rabbitTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void publishCallback(PaymentMessage message) {
        publish(PaymentMqConstants.ROUTING_CALLBACK, message);
    }

    public void publishSuccess(PaymentMessage message) {
        publish(PaymentMqConstants.ROUTING_SUCCESS, message);
    }

    public void publishReconciliation(PaymentMessage message) {
        publish(PaymentMqConstants.ROUTING_RECONCILIATION, message);
    }

    private void publish(String routingKey, PaymentMessage message) {
        if (message.getMessageId() == null) {
            message.setMessageId(String.valueOf(snowflakeIdGenerator.nextId()));
        }
        rabbitTemplate.convertAndSend(PaymentMqConstants.EXCHANGE_PAYMENT, routingKey, message);
    }
}
