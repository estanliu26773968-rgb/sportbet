package com.sportbet.crypto.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class CryptoWithdrawConsumer {

    @RabbitListener(queues = CryptoMqConstants.QUEUE_CRYPTO_WITHDRAW)
    public void onMessage(CryptoMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("crypto withdraw event, bizNo={}, event={}", message.getBizNo(), message.getEventType());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("crypto.withdraw consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
