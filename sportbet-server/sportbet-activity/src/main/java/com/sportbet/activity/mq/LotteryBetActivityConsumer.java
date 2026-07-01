package com.sportbet.activity.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.service.ActivityService;
import com.sportbet.lottery.mq.LotteryMessage;
import com.sportbet.lottery.mq.LotteryMqConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class LotteryBetActivityConsumer {

    private final ActivityService activityService;

    public LotteryBetActivityConsumer(ActivityService activityService) {
        this.activityService = activityService;
    }

    @RabbitListener(queues = LotteryMqConstants.QUEUE_LOTTERY_BET)
    public void onMessage(LotteryMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            if (message != null && message.getUserId() != null && message.getAmount() != null) {
                String bizRef = message.getOrderNo() != null ? message.getOrderNo() : message.getMessageId();
                activityService.processBetTurnover(message.getUserId(), TurnoverSource.LOTTERY_BET,
                        message.getAmount(), bizRef);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("activity lottery.bet consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
