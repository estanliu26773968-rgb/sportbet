package com.sportbet.sportsbook.parlay.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.common.mq.MqIdempotentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class ParlayBetPlacedConsumer {

    private final MqIdempotentService idempotentService;

    public ParlayBetPlacedConsumer(MqIdempotentService idempotentService) {
        this.idempotentService = idempotentService;
    }

    @RabbitListener(queues = ParlayMqConstants.QUEUE_PARLAY_BET_PLACED)
    public void onMessage(ParlayMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        String msgId = message.getMessageId() != null ? message.getMessageId() : message.getOrderNo();
        if (!idempotentService.tryConsume(msgId, ParlayMqConstants.QUEUE_PARLAY_BET_PLACED, "parlay-bet-placed")) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            log.info("ParlayBetPlaced event received, orderNo={}, userId={}, betCount={}, stake={}",
                    message.getOrderNo(), message.getUserId(), message.getBetCount(), message.getStakeAmount());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("parlay bet placed consumer failed, orderNo={}", message.getOrderNo(), ex);
            idempotentService.markFailed(msgId, ParlayMqConstants.QUEUE_PARLAY_BET_PLACED, ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
