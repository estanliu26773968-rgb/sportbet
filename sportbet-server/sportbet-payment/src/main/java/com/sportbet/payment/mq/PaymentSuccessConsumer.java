package com.sportbet.payment.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class PaymentSuccessConsumer {

    @RabbitListener(queues = PaymentMqConstants.QUEUE_PAYMENT_SUCCESS)
    public void onMessage(PaymentMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("payment success event, orderNo={}, ledgerId={}", message.getOrderNo(), message.getLedgerId());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("payment.success consume failed, messageId={}", message.getMessageId(), ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
