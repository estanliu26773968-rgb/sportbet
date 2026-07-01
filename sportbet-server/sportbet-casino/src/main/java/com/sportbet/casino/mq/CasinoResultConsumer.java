package com.sportbet.casino.mq;

import com.rabbitmq.client.Channel;
import com.sportbet.casino.service.CasinoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class CasinoResultConsumer {

    private final CasinoService casinoService;

    public CasinoResultConsumer(CasinoService casinoService) {
        this.casinoService = casinoService;
    }

    @RabbitListener(queues = CasinoMqConstants.QUEUE_CASINO_RESULT)
    public void onMessage(CasinoMessage message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("casino result event, tableId={}, roundNo={}, result={}",
                    message.getTableId(), message.getRoundNo(), message.getGameResult());
            if (message.getTableId() != null && message.getRoundNo() != null && message.getGameResult() != null) {
                casinoService.settleByRound(message.getTableId(), message.getRoundNo(),
                        message.getGameResult(), message.getCallbackId());
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("casino.result consume failed", ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
