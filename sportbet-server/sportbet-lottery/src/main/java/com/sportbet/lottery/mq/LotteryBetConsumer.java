package com.sportbet.lottery.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class LotteryBetConsumer {

    @RabbitListener(queues = LotteryMqConstants.QUEUE_LOTTERY_BET)
    public void onMessage(LotteryMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("lottery.bet consumed, orderNo={}, issueNo={}", message.getOrderNo(), message.getIssueNo());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("lottery.bet consume failed", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
