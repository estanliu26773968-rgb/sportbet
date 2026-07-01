package com.sportbet.payment.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class PaymentCallbackConsumer {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public PaymentCallbackConsumer(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = PaymentMqConstants.QUEUE_PAYMENT_CALLBACK)
    public void onMessage(PaymentMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            PaymentCallbackDTO callback = objectMapper.readValue(message.getIdempotentKey(), PaymentCallbackDTO.class);
            paymentService.handleCallback(callback, "mq-consumer");
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("payment.callback consume failed, messageId={}", message.getMessageId(), ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
