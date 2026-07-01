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
public class SlotSettlementConsumer {

    @RabbitListener(queues = SlotMqConstants.QUEUE_SLOT_SETTLEMENT)
    public void onMessage(SlotMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("slot settlement event, bizNo={}", message.getBizNo());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("slot.settlement consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
