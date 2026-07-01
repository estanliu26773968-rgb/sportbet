package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.sportsbook.mq.SportsbookMessage;
import com.sportbet.sportsbook.mq.SportsbookMqConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SportsbookBetActivityConsumer {

    private final ActivityService activityService;

    public SportsbookBetActivityConsumer(ActivityService activityService) {
        this.activityService = activityService;
    }

    @RabbitListener(queues = SportsbookMqConstants.QUEUE_SPORTSBOOK_BET)
    public void onMessage(SportsbookMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && "BET_PLACED".equals(message.getEventType()) && message.getUserId() != null) {
                activityService.processBetTurnover(message.getUserId(), TurnoverSource.SPORT_BET,
                        message.getAmount(), message.getBizNo());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity sportsbook.bet consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
