package com.sportbet.lottery.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.lottery.service.LotteryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class LotteryChaseConsumer {

    private final LotteryService lotteryService;

    public LotteryChaseConsumer(LotteryService lotteryService) {
        this.lotteryService = lotteryService;
    }

    @RabbitListener(queues = LotteryMqConstants.QUEUE_LOTTERY_CHASE)
    public void onMessage(LotteryMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("lottery.chase consumed, chaseNo={}, issueNo={}", message.getChaseNo(), message.getIssueNo());
            if (message.getChaseNo() != null && message.getIssueNo() != null) {
                lotteryService.processChaseNextPeriod(message.getChaseNo(), message.getIssueNo());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("lottery.chase consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
