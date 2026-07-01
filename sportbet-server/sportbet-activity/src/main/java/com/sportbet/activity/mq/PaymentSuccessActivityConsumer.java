package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.payment.mq.PaymentMessage;
import com.sportbet.payment.mq.PaymentMqConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class PaymentSuccessActivityConsumer {

    private final ActivityService activityService;

    public PaymentSuccessActivityConsumer(ActivityService activityService) {
        this.activityService = activityService;
    }

    @RabbitListener(queues = PaymentMqConstants.QUEUE_PAYMENT_SUCCESS)
    public void onMessage(PaymentMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && "RECHARGE_SUCCESS".equals(message.getEventType())
                    && message.getUserId() != null) {
                log.info("activity consume payment.success, userId={}, orderNo={}",
                        message.getUserId(), message.getOrderNo());
                activityService.processPaymentSuccess(message.getUserId(), message.getOrderNo(), message.getAmount());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity payment.success consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
