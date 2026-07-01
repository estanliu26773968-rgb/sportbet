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
public class LotteryResultConsumer {

    private final LotteryService lotteryService;

    public LotteryResultConsumer(LotteryService lotteryService) {
        this.lotteryService = lotteryService;
    }

    @RabbitListener(queues = LotteryMqConstants.QUEUE_LOTTERY_RESULT)
    public void onMessage(LotteryMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("lottery.result consumed, issueNo={}", message.getIssueNo());
            lotteryService.settleByIssue(message.getIssueNo(), message.getDrawNumbers(), message.getCallbackId());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("lottery.result consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
