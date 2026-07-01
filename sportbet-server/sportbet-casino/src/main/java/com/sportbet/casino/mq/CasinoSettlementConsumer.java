package com.sportbet.casino.mq;

import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class CasinoSettlementConsumer {

    @RabbitListener(queues = CasinoMqConstants.QUEUE_CASINO_SETTLEMENT)
    public void onMessage(CasinoMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("casino settlement event, tableId={}, roundNo={}",
                    message.getTableId(), message.getRoundNo());
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("casino.settlement consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
