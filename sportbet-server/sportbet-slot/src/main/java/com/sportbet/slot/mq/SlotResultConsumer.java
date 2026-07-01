package com.sportbet.slot.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SlotResultConsumer {

    @RabbitListener(queues = SlotMqConstants.QUEUE_SLOT_RESULT)
    public void onMessage(SlotMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("slot result event, spinNo={}", message.getSpinNo());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("slot.result consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
