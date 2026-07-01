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
public class CryptoConfirmationConsumer {

    @RabbitListener(queues = CryptoMqConstants.QUEUE_CRYPTO_CONFIRMATION)
    public void onMessage(CryptoMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("crypto confirmation update, bizNo={}, confirmations={}",
                    message.getBizNo(), message.getConfirmations());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("crypto.confirmation consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
