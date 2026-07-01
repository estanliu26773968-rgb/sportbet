package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.slot.mq.SlotMessage;
import com.sportbet.slot.mq.SlotMqConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SlotSpinActivityConsumer {

    private final ActivityService activityService;

    public SlotSpinActivityConsumer(ActivityService activityService) {
        this.activityService = activityService;
    }

    @RabbitListener(queues = SlotMqConstants.QUEUE_SLOT_SPIN)
    public void onMessage(SlotMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && "SPIN".equals(message.getEventType()) && message.getUserId() != null) {
                activityService.processBetTurnover(message.getUserId(), TurnoverSource.SLOT_SPIN,
                        message.getAmount(), message.getBizNo());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity slot.spin consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
