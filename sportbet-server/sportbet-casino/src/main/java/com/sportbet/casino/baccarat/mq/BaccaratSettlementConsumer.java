package com.sportbet.casino.baccarat.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class BaccaratSettlementConsumer {

    @RabbitListener(queues = BaccaratMqConstants.QUEUE_SETTLEMENT)
    public void onMessage(BaccaratMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("baccarat settlement event, tableId={}, roundNo={}, result={}",
                    message.getTableId(), message.getRoundNo(), message.getGameResult());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("baccarat.settlement consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
