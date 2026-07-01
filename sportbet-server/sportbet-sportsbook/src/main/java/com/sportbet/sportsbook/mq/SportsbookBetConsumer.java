package com.sportbet.sportsbook.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SportsbookBetConsumer {

    @RabbitListener(queues = SportsbookMqConstants.QUEUE_SPORTSBOOK_BET)
    public void onMessage(SportsbookMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("sportsbook bet event, bizNo={}, userId={}", message.getBizNo(), message.getUserId());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("sportsbook.bet consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
