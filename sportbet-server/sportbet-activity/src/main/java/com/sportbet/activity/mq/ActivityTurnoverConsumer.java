package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class ActivityTurnoverConsumer {

    @RabbitListener(queues = ActivityMqConstants.QUEUE_ACTIVITY_TURNOVER)
    public void onMessage(ActivityMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null) {
                log.info("activity turnover event, userId={}, source={}, amount={}",
                        message.getUserId(), message.getSourceType(), message.getAmount());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity.turnover consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
