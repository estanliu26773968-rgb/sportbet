package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.activity.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class ActivityRewardConsumer {

    private final ActivityService activityService;

    public ActivityRewardConsumer(ActivityService activityService) {
        this.activityService = activityService;
    }

    @RabbitListener(queues = ActivityMqConstants.QUEUE_ACTIVITY_REWARD)
    public void onMessage(ActivityMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && message.getRewardNo() != null) {
                activityService.settleReward(message.getRewardNo());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity.reward consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
